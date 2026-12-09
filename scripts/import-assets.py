#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Pourya FA
"""Turn Gemini output into Android resources (docs/ASSETS.md section 5).

Python 3 + Pillow only. Subcommands:

  app-icon <png|svg> --module apps/music
      PNG: adaptive foreground + monochrome as WebP per density
      (mipmap-mdpi..xxxhdpi, 108..432 px), after checking the glyph
      bounding box fits the 66 dp safe zone of the 108 dp canvas.
      SVG: foreground + monochrome as vector drawables, glyph scaled
      into the safe zone. Either way a 512 px store icon is written
      to <module>/store/icon-512.png and the adaptive-icon XML is
      pointed at the new layers.
  pack-icon <png|svg> --name phone
      One icon-pack drawable under packs/icons: 192 px PNG
      (drawable-xxxhdpi) or a 48 dp vector drawable. Prints the
      appfilter.xml line to add for it.
  wallpaper <png> --name still-sea [--bundle launcher|pack]
      1440x3120 WebP q90 (cover-crop) plus a 360x780 thumbnail under
      the launcher's or the wallpaper pack's assets/wallpapers/.
      Refuses images whose mean luminance exceeds 12%.

  --self-test   generate fake inputs in a temp dir and check outputs

Files that break the rules in docs/ASSETS.md are refused with the
reason printed; nothing is written for a refused input.
"""
import argparse
import math
import os
import re
import sys
import tempfile
import xml.etree.ElementTree as ET

try:
    from PIL import Image, ImageDraw
except ImportError:  # pragma: no cover - depends on the machine
    Image = None
    ImageDraw = None

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# Adaptive icon: 108 dp canvas, glyph inside the central 66 dp.
SAFE_FRACTION = 66.0 / 108.0
DENSITIES = [("mdpi", 108), ("hdpi", 162), ("xhdpi", 216),
             ("xxhdpi", 324), ("xxxhdpi", 432)]
STORE_SIZE = 512
PACK_ICON_PX = 192
WALLPAPER_SIZE = (1440, 3120)
THUMB_SIZE = (360, 780)
MAX_MEAN_LUMINANCE = 0.12
MAX_WALLPAPER_BYTES = 1_500_000
NAME_RE = re.compile(r"^[a-z0-9][a-z0-9_-]*$")


class AssetError(Exception):
    """Input breaks the asset rules; message says why."""


def require_pillow():
    if Image is None:
        raise AssetError("Pillow is required: pip install Pillow")


def check_name(name):
    if not NAME_RE.match(name):
        raise AssetError(
            "name %r must be lowercase letters, digits, '-' or '_'" % name)
    return name


def resource_name(name):
    return name.replace("-", "_")


def write_file(path, data, written):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    mode = "wb" if isinstance(data, bytes) else "w"
    with open(path, mode) as handle:
        handle.write(data)
    written.append(path)


def remove_if_exists(path, written):
    if os.path.exists(path):
        os.remove(path)
        written.append(path + " (removed)")


# ---------------------------------------------------------------- PNG icons

def glyph_bbox(image):
    """Bounding box of the glyph: non-transparent, non-black pixels."""
    rgba = image.convert("RGBA")
    width, height = rgba.size
    pixels = rgba.load()
    min_x, min_y, max_x, max_y = width, height, -1, -1
    step = max(1, min(width, height) // 512)
    for y in range(0, height, step):
        for x in range(0, width, step):
            red, green, blue, alpha = pixels[x, y]
            if alpha > 16 and max(red, green, blue) > 16:
                min_x = min(min_x, x)
                min_y = min(min_y, y)
                max_x = max(max_x, x)
                max_y = max(max_y, y)
    if max_x < 0:
        raise AssetError("no glyph found (image is blank or all black)")
    return (min_x, min_y, max_x + step, max_y + step)


def check_safe_zone(image):
    width, height = image.size
    if width != height:
        raise AssetError("app icon must be square, got %dx%d" % (width, height))
    left, top, right, bottom = glyph_bbox(image)
    margin = (1.0 - SAFE_FRACTION) / 2.0 * width
    if left < margin or top < margin or right > width - margin \
            or bottom > height - margin:
        raise AssetError(
            "glyph bounding box (%d,%d)-(%d,%d) leaves the 66 dp safe zone "
            "of the %d px canvas (keep %.0f px margins); regenerate with "
            "the glyph in the middle 60%%"
            % (left, top, right, bottom, width, margin))


def transparent_glyph(image):
    """Glyph on transparency: black background becomes transparent."""
    rgba = image.convert("RGBA")
    alpha = rgba.getchannel("A")
    if alpha.getextrema()[0] < 250:
        return rgba  # already has transparency; trust it
    # Opaque input: derive alpha from brightness so black drops out.
    grey = rgba.convert("L")
    out = rgba.copy()
    out.putalpha(grey)
    return out


def monochrome_of(glyph):
    white = Image.new("RGBA", glyph.size, (255, 255, 255, 255))
    white.putalpha(glyph.getchannel("A"))
    return white


def store_icon_from_raster(image):
    """512 px full icon: glyph centred on pure black."""
    glyph = transparent_glyph(image).resize(
        (STORE_SIZE, STORE_SIZE), Image.LANCZOS)
    canvas = Image.new("RGBA", (STORE_SIZE, STORE_SIZE), (0, 0, 0, 255))
    canvas.alpha_composite(glyph)
    return canvas.convert("RGB")


# ---------------------------------------------------------------- SVG subset

SVG_ELEMENTS = ("path", "circle", "rect", "line", "polyline")
NAMED_COLOURS = {"white": "#FFFFFFFF", "black": "#FF000000",
                 "currentcolor": "#FFFFFFFF", "none": "#00000000"}


def local_name(tag):
    return tag.rsplit("}", 1)[-1]


def fmt(value):
    text = "%.3f" % value
    return text.rstrip("0").rstrip(".") or "0"


def svg_colour(value, default):
    if value is None:
        return default
    value = value.strip().lower()
    if value in NAMED_COLOURS:
        return NAMED_COLOURS[value]
    match = re.fullmatch(r"#([0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})", value)
    if match:
        digits = match.group(1)
        if len(digits) == 3:
            digits = "".join(c * 2 for c in digits)
        if len(digits) == 6:
            digits = "ff" + digits
        return "#" + digits.upper()
    raise AssetError("unsupported SVG colour %r (use hex or currentColor)"
                     % value)


class SvgShape:
    """One supported element, normalised to path data plus paint."""

    def __init__(self, path_data, fill, stroke, stroke_width, cap, join,
                 points):
        self.path_data = path_data
        self.fill = fill
        self.stroke = stroke
        self.stroke_width = stroke_width
        self.cap = cap
        self.join = join
        self.points = points  # flattened outline, for rasterising/bbox


def parse_svg(path):
    """Parse the Lucide subset; refuse anything outside it."""
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError as error:
        raise AssetError("not valid SVG/XML: %s" % error)
    if local_name(root.tag) != "svg":
        raise AssetError("root element must be <svg>")
    view_box = root.get("viewBox", "0 0 24 24").replace(",", " ").split()
    if len(view_box) != 4:
        raise AssetError("viewBox must have four numbers")
    try:
        view_box = [float(v) for v in view_box]
    except ValueError:
        raise AssetError("viewBox must have four numbers")
    inherited = {key: root.get(key) for key in
                 ("fill", "stroke", "stroke-width", "stroke-linecap",
                  "stroke-linejoin")}
    shapes = []
    for element in root:
        name = local_name(element.tag)
        if name not in SVG_ELEMENTS:
            raise AssetError(
                "unsupported SVG element <%s>; only %s are allowed "
                "(Lucide subset, docs/ASSETS.md section 2)"
                % (name, ", ".join(SVG_ELEMENTS)))
        if element.get("transform"):
            raise AssetError("SVG transforms are not supported")
        attrs = dict(inherited)
        for key in attrs:
            if element.get(key) is not None:
                attrs[key] = element.get(key)
        fill = svg_colour(attrs["fill"], "#00000000")
        stroke = svg_colour(attrs["stroke"], "#00000000")
        try:
            stroke_width = float(attrs["stroke-width"] or 2)
        except ValueError:
            raise AssetError("stroke-width must be a number")
        cap = attrs["stroke-linecap"] or "round"
        join = attrs["stroke-linejoin"] or "round"
        if cap not in ("round", "butt", "square") \
                or join not in ("round", "miter", "bevel"):
            raise AssetError("unsupported stroke-linecap/linejoin")
        path_data, points = shape_path(element, name)
        shapes.append(SvgShape(path_data, fill, stroke, stroke_width,
                               cap, join, points))
    if not shapes:
        raise AssetError("SVG contains no shapes")
    check_svg_bbox(shapes, view_box)
    return view_box, shapes


def check_svg_bbox(shapes, view_box):
    min_x, min_y, width, height = view_box
    for shape in shapes:
        pad = shape.stroke_width / 2.0
        for x, y in shape.points:
            if x - pad < min_x - 0.01 or y - pad < min_y - 0.01 \
                    or x + pad > min_x + width + 0.01 \
                    or y + pad > min_y + height + 0.01:
                raise AssetError(
                    "glyph leaves the viewBox at (%.1f, %.1f); keep it "
                    "inside the 24x24 grid" % (x, y))


def num(element, attr, default=0.0):
    value = element.get(attr)
    if value is None:
        return default
    try:
        return float(value)
    except ValueError:
        raise AssetError("%s must be a number, got %r" % (attr, value))


def shape_path(element, name):
    """Return (Android pathData, flattened points) for one element."""
    if name == "path":
        data = element.get("d", "").strip()
        if not data:
            raise AssetError("<path> without d attribute")
        return data, flatten_path(data)
    if name == "circle":
        cx, cy, r = num(element, "cx"), num(element, "cy"), num(element, "r")
        if r <= 0:
            raise AssetError("<circle> needs a positive r")
        data = ("M%s,%s a%s,%s 0 1,0 %s,0 a%s,%s 0 1,0 %s,0"
                % (fmt(cx - r), fmt(cy), fmt(r), fmt(r), fmt(2 * r),
                   fmt(r), fmt(r), fmt(-2 * r)))
        points = [(cx + r * math.cos(a), cy + r * math.sin(a))
                  for a in [i * math.pi / 16 for i in range(33)]]
        return data, points
    if name == "rect":
        x, y = num(element, "x"), num(element, "y")
        width, height = num(element, "width"), num(element, "height")
        if width <= 0 or height <= 0:
            raise AssetError("<rect> needs positive width/height")
        rx = min(num(element, "rx"), width / 2)
        ry = min(num(element, "ry", rx), height / 2)
        if rx == 0 or ry == 0:
            points = [(x, y), (x + width, y), (x + width, y + height),
                      (x, y + height), (x, y)]
        else:
            points = rounded_rect_points(x, y, width, height, rx, ry)
        return points_to_path(points), points
    if name == "line":
        points = [(num(element, "x1"), num(element, "y1")),
                  (num(element, "x2"), num(element, "y2"))]
        return points_to_path(points), points
    # polyline
    raw = element.get("points", "").replace(",", " ").split()
    if len(raw) < 4 or len(raw) % 2:
        raise AssetError("<polyline> needs at least two points")
    try:
        values = [float(v) for v in raw]
    except ValueError:
        raise AssetError("<polyline> points must be numbers")
    points = list(zip(values[0::2], values[1::2]))
    return points_to_path(points), points


def rounded_rect_points(x, y, width, height, rx, ry):
    points = []
    corners = [(x + width - rx, y + ry, -90), (x + width - rx, y + height - ry, 0),
               (x + rx, y + height - ry, 90), (x + rx, y + ry, 180)]
    for cx, cy, start in corners:
        for i in range(9):
            angle = math.radians(start + i * 90 / 8)
            points.append((cx + rx * math.cos(angle),
                           cy + ry * math.sin(angle)))
    points.append(points[0])
    return points


def points_to_path(points):
    parts = ["M%s,%s" % (fmt(points[0][0]), fmt(points[0][1]))]
    parts += ["L%s,%s" % (fmt(x), fmt(y)) for x, y in points[1:]]
    return " ".join(parts)


PATH_TOKEN_RE = re.compile(
    r"([MLHVCSQTAZmlhvcsqtaz])|(-?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?)")


def flatten_path(data):
    """Flatten SVG path data to points (for bbox checks and rasterising).

    Supports the full command set Lucide uses: M L H V C S Q T A Z,
    absolute and relative, with implicit repeats.
    """
    tokens = []
    pos = 0
    for match in PATH_TOKEN_RE.finditer(data):
        if data[pos:match.start()].strip(" ,\t\n"):
            raise AssetError("unsupported characters in path data")
        pos = match.end()
        tokens.append(match.group(1) or float(match.group(2)))
    if data[pos:].strip(" ,\t\n"):
        raise AssetError("unsupported characters in path data")

    points = []
    index = 0
    command = None
    current = (0.0, 0.0)
    start = (0.0, 0.0)
    last_cubic = None
    last_quad = None

    def take(count):
        nonlocal index
        values = tokens[index:index + count]
        if len(values) < count or any(isinstance(v, str) for v in values):
            raise AssetError("path data ends mid-command")
        index += count
        return values

    def add(point):
        nonlocal current
        current = point
        points.append(point)

    while index < len(tokens):
        if isinstance(tokens[index], str):
            command = tokens[index]
            index += 1
            if command in "Zz":
                add(start)
                command = None
                continue
        if command is None:
            raise AssetError("path data must start with a command")
        relative = command.islower()
        op = command.upper()
        base = current if relative else (0.0, 0.0)
        if op == "M":
            x, y = take(2)
            add((base[0] + x, base[1] + y))
            start = current
            command = "l" if relative else "L"
            last_cubic = last_quad = None
        elif op == "L":
            x, y = take(2)
            add((base[0] + x, base[1] + y))
            last_cubic = last_quad = None
        elif op == "H":
            (x,) = take(1)
            add((base[0] + x, current[1]))
            last_cubic = last_quad = None
        elif op == "V":
            (y,) = take(1)
            add((current[0], base[1] + y))
            last_cubic = last_quad = None
        elif op == "C":
            x1, y1, x2, y2, x, y = take(6)
            c1 = (base[0] + x1, base[1] + y1)
            c2 = (base[0] + x2, base[1] + y2)
            end = (base[0] + x, base[1] + y)
            points.extend(cubic_points(current, c1, c2, end))
            current = end
            last_cubic, last_quad = c2, None
        elif op == "S":
            x2, y2, x, y = take(4)
            c1 = current if last_cubic is None else (
                2 * current[0] - last_cubic[0],
                2 * current[1] - last_cubic[1])
            c2 = (base[0] + x2, base[1] + y2)
            end = (base[0] + x, base[1] + y)
            points.extend(cubic_points(current, c1, c2, end))
            current = end
            last_cubic, last_quad = c2, None
        elif op == "Q":
            x1, y1, x, y = take(4)
            control = (base[0] + x1, base[1] + y1)
            end = (base[0] + x, base[1] + y)
            points.extend(quad_points(current, control, end))
            current = end
            last_quad, last_cubic = control, None
        elif op == "T":
            x, y = take(2)
            control = current if last_quad is None else (
                2 * current[0] - last_quad[0],
                2 * current[1] - last_quad[1])
            end = (base[0] + x, base[1] + y)
            points.extend(quad_points(current, control, end))
            current = end
            last_quad, last_cubic = control, None
        elif op == "A":
            rx, ry, rotation, large, sweep, x, y = take(7)
            end = (base[0] + x, base[1] + y)
            points.extend(arc_points(current, end, rx, ry, rotation,
                                     large, sweep))
            current = end
            last_cubic = last_quad = None
        else:  # pragma: no cover - tokeniser only emits known commands
            raise AssetError("unsupported path command %r" % command)
    if not points:
        raise AssetError("empty path data")
    return points


def cubic_points(p0, p1, p2, p3, steps=24):
    out = []
    for i in range(1, steps + 1):
        t = i / steps
        mt = 1 - t
        out.append((
            mt ** 3 * p0[0] + 3 * mt * mt * t * p1[0]
            + 3 * mt * t * t * p2[0] + t ** 3 * p3[0],
            mt ** 3 * p0[1] + 3 * mt * mt * t * p1[1]
            + 3 * mt * t * t * p2[1] + t ** 3 * p3[1]))
    return out


def quad_points(p0, p1, p2, steps=16):
    out = []
    for i in range(1, steps + 1):
        t = i / steps
        mt = 1 - t
        out.append((mt * mt * p0[0] + 2 * mt * t * p1[0] + t * t * p2[0],
                    mt * mt * p0[1] + 2 * mt * t * p1[1] + t * t * p2[1]))
    return out


def arc_points(p0, p1, rx, ry, rotation, large_arc, sweep):
    """Endpoint-to-centre arc flattening (SVG 1.1 appendix F.6)."""
    if rx == 0 or ry == 0 or p0 == p1:
        return [p1]
    rx, ry = abs(rx), abs(ry)
    phi = math.radians(rotation % 360)
    cos_phi, sin_phi = math.cos(phi), math.sin(phi)
    dx, dy = (p0[0] - p1[0]) / 2, (p0[1] - p1[1]) / 2
    x1 = cos_phi * dx + sin_phi * dy
    y1 = -sin_phi * dx + cos_phi * dy
    scale = (x1 * x1) / (rx * rx) + (y1 * y1) / (ry * ry)
    if scale > 1:
        rx *= math.sqrt(scale)
        ry *= math.sqrt(scale)
    numerator = rx * rx * ry * ry - rx * rx * y1 * y1 - ry * ry * x1 * x1
    denominator = rx * rx * y1 * y1 + ry * ry * x1 * x1
    factor = math.sqrt(max(0.0, numerator / denominator))
    if bool(large_arc) == bool(sweep):
        factor = -factor
    cx1 = factor * rx * y1 / ry
    cy1 = -factor * ry * x1 / rx
    cx = cos_phi * cx1 - sin_phi * cy1 + (p0[0] + p1[0]) / 2
    cy = sin_phi * cx1 + cos_phi * cy1 + (p0[1] + p1[1]) / 2

    def angle(ux, uy, vx, vy):
        dot = (ux * vx + uy * vy) / (math.hypot(ux, uy) * math.hypot(vx, vy))
        result = math.acos(max(-1.0, min(1.0, dot)))
        return -result if ux * vy - uy * vx < 0 else result

    theta = angle(1, 0, (x1 - cx1) / rx, (y1 - cy1) / ry)
    delta = angle((x1 - cx1) / rx, (y1 - cy1) / ry,
                  (-x1 - cx1) / rx, (-y1 - cy1) / ry)
    if not sweep and delta > 0:
        delta -= 2 * math.pi
    elif sweep and delta < 0:
        delta += 2 * math.pi
    steps = max(8, int(abs(delta) / (math.pi / 24)))
    out = []
    for i in range(1, steps + 1):
        t = theta + delta * i / steps
        ex, ey = rx * math.cos(t), ry * math.sin(t)
        out.append((cos_phi * ex - sin_phi * ey + cx,
                    sin_phi * ex + cos_phi * ey + cy))
    out[-1] = p1
    return out


def vector_drawable(view_box, shapes, size_dp, viewport, group=None,
                    monochrome=False):
    """Android vector drawable XML for the parsed shapes."""
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             '<!-- Generated by scripts/import-assets.py; do not edit. -->',
             '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
             '    android:width="%sdp" android:height="%sdp"'
             % (fmt(size_dp), fmt(size_dp)),
             '    android:viewportWidth="%s" android:viewportHeight="%s">'
             % (fmt(viewport), fmt(viewport))]
    indent = "    "
    if group is not None:
        translate, scale = group
        lines.append('    <group android:translateX="%s" '
                     'android:translateY="%s" android:scaleX="%s" '
                     'android:scaleY="%s">'
                     % (fmt(translate), fmt(translate), fmt(scale), fmt(scale)))
        indent = "        "
    for shape in shapes:
        fill = "#FFFFFFFF" if monochrome and shape.fill != "#00000000" \
            else shape.fill
        stroke = "#FFFFFFFF" if monochrome else shape.stroke
        lines.append('%s<path android:pathData="%s"' % (indent, shape.path_data))
        lines.append('%s    android:fillColor="%s"' % (indent, fill))
        if stroke != "#00000000":
            lines.append('%s    android:strokeColor="%s"' % (indent, stroke))
            lines.append('%s    android:strokeWidth="%s"'
                         % (indent, fmt(shape.stroke_width)))
            lines.append('%s    android:strokeLineCap="%s"'
                         % (indent, shape.cap))
            lines.append('%s    android:strokeLineJoin="%s" />'
                         % (indent, shape.join))
        else:
            lines[-1] += " />"
    if group is not None:
        lines.append("    </group>")
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def rasterise_svg(view_box, shapes, size, glyph_fraction, background):
    """Draw the shapes with Pillow (supersampled) for store/pack icons."""
    require_pillow()
    factor = 4
    canvas = Image.new("RGBA", (size * factor, size * factor), background)
    draw = ImageDraw.Draw(canvas)
    min_x, min_y, width, height = view_box
    scale = size * factor * glyph_fraction / max(width, height)
    offset_x = (size * factor - width * scale) / 2 - min_x * scale
    offset_y = (size * factor - height * scale) / 2 - min_y * scale

    def place(points):
        return [(x * scale + offset_x, y * scale + offset_y)
                for x, y in points]

    for shape in shapes:
        points = place(shape.points)
        if shape.fill != "#00000000":
            draw.polygon(points, fill=hex_to_rgba(shape.fill))
        if shape.stroke != "#00000000":
            width_px = max(1, round(shape.stroke_width * scale))
            draw.line(points, fill=hex_to_rgba(shape.stroke),
                      width=width_px, joint="curve")
            if shape.cap == "round":
                radius = width_px / 2
                for x, y in (points[0], points[-1]):
                    draw.ellipse([x - radius, y - radius,
                                  x + radius, y + radius],
                                 fill=hex_to_rgba(shape.stroke))
    return canvas.resize((size, size), Image.LANCZOS)


def hex_to_rgba(value):
    digits = value.lstrip("#")
    alpha, red, green, blue = (int(digits[i:i + 2], 16) for i in (0, 2, 4, 6))
    return (red, green, blue, alpha)


# ------------------------------------------------------------------ commands

BACKGROUND_XML = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FF000000"
        android:pathData="M0,0h108v108h-108z" />
</vector>
"""


def adaptive_icon_xml(layer_ref):
    return """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="%s/ic_launcher_foreground" />
    <monochrome android:drawable="%s/ic_launcher_monochrome" />
</adaptive-icon>
""" % (layer_ref, layer_ref)


def is_svg(path):
    return path.lower().endswith(".svg")


def cmd_app_icon(root, source, module):
    require_pillow()
    module_dir = os.path.join(root, module)
    if not os.path.isdir(module_dir):
        raise AssetError("module %r not found under the repo root" % module)
    res = os.path.join(module_dir, "src", "main", "res")
    written = []
    if is_svg(source):
        view_box, shapes = parse_svg(source)
        # Scale the 24-unit grid into the 66 dp safe zone of 108 dp.
        scale = 66.0 / max(view_box[2], view_box[3])
        translate = (108.0 - max(view_box[2], view_box[3]) * scale) / 2.0
        # Shapes are drawn from the viewBox origin; fold it in.
        translate -= view_box[0] * scale
        for layer, mono in (("ic_launcher_foreground", False),
                            ("ic_launcher_monochrome", True)):
            xml = vector_drawable(view_box, shapes, 108, 108,
                                  group=(translate, scale), monochrome=mono)
            write_file(os.path.join(res, "drawable", layer + ".xml"),
                       xml, written)
        for density, _ in DENSITIES:
            for layer in ("ic_launcher_foreground", "ic_launcher_monochrome"):
                remove_if_exists(os.path.join(
                    res, "mipmap-" + density, layer + ".webp"), written)
        layer_ref = "@drawable"
        store = rasterise_svg(view_box, shapes, STORE_SIZE, SAFE_FRACTION,
                              (0, 0, 0, 255)).convert("RGB")
    else:
        image = Image.open(source)
        check_safe_zone(image)
        glyph = transparent_glyph(image)
        mono = monochrome_of(glyph)
        for density, size in DENSITIES:
            for layer, layer_image in (("ic_launcher_foreground", glyph),
                                       ("ic_launcher_monochrome", mono)):
                resized = layer_image.resize((size, size), Image.LANCZOS)
                path = os.path.join(res, "mipmap-" + density, layer + ".webp")
                os.makedirs(os.path.dirname(path), exist_ok=True)
                resized.save(path, "WEBP", lossless=True)
                written.append(path)
        for layer in ("ic_launcher_foreground", "ic_launcher_monochrome"):
            remove_if_exists(os.path.join(res, "drawable", layer + ".xml"),
                             written)
        layer_ref = "@mipmap"
        store = store_icon_from_raster(image)
    background = os.path.join(res, "drawable", "ic_launcher_background.xml")
    if not os.path.exists(background):
        write_file(background, BACKGROUND_XML, written)
    write_file(os.path.join(res, "mipmap-anydpi-v26", "ic_launcher.xml"),
               adaptive_icon_xml(layer_ref), written)
    store_path = os.path.join(module_dir, "store", "icon-512.png")
    os.makedirs(os.path.dirname(store_path), exist_ok=True)
    store.save(store_path, "PNG")
    written.append(store_path)
    return written


def cmd_pack_icon(root, source, name):
    require_pillow()
    name = resource_name(check_name(name))
    res = os.path.join(root, "packs", "icons", "src", "main", "res")
    written = []
    drawable = "ic_pack_" + name
    if is_svg(source):
        view_box, shapes = parse_svg(source)
        # Glyph fills the 48 dp tile; the pack's iconback is the squircle.
        scale = 48.0 / max(view_box[2], view_box[3])
        translate = -view_box[0] * scale
        xml = vector_drawable(view_box, shapes, 48, 48,
                              group=(translate, scale))
        write_file(os.path.join(res, "drawable", drawable + ".xml"),
                   xml, written)
        remove_if_exists(os.path.join(
            res, "drawable-xxxhdpi", drawable + ".png"), written)
    else:
        image = Image.open(source).convert("RGBA")
        if image.size[0] != image.size[1]:
            raise AssetError("pack icon must be square, got %dx%d"
                             % image.size)
        glyph_bbox(image)  # refuse blank input
        path = os.path.join(res, "drawable-xxxhdpi", drawable + ".png")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        image.resize((PACK_ICON_PX, PACK_ICON_PX), Image.LANCZOS).save(
            path, "PNG")
        written.append(path)
        remove_if_exists(os.path.join(res, "drawable", drawable + ".xml"),
                         written)
    written.append('appfilter: <item component="ComponentInfo{pkg/activity}" '
                   'drawable="%s"/>' % drawable)
    return written


def cover_crop(image, size):
    target_w, target_h = size
    scale = max(target_w / image.size[0], target_h / image.size[1])
    resized = image.resize(
        (round(image.size[0] * scale), round(image.size[1] * scale)),
        Image.LANCZOS)
    left = (resized.size[0] - target_w) // 2
    top = (resized.size[1] - target_h) // 2
    return resized.crop((left, top, left + target_w, top + target_h))


def mean_luminance(image):
    grey = image.convert("L").resize((90, 195), Image.BILINEAR)
    pixels = list(grey.getdata())
    return sum(pixels) / len(pixels) / 255.0


def cmd_wallpaper(root, source, name, bundle):
    require_pillow()
    name = check_name(name)
    image = Image.open(source).convert("RGB")
    wallpaper = cover_crop(image, WALLPAPER_SIZE)
    luminance = mean_luminance(wallpaper)
    if luminance > MAX_MEAN_LUMINANCE:
        raise AssetError(
            "mean luminance %.1f%% exceeds the 12%% limit "
            "(docs/ASSETS.md section 4); regenerate darker"
            % (luminance * 100))
    if bundle == "launcher":
        base = os.path.join(root, "launcher", "src", "main", "assets")
    else:
        base = os.path.join(root, "packs", "wallpapers", "src", "main",
                            "assets")
    written = []
    path = os.path.join(base, "wallpapers", name + ".webp")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    wallpaper.save(path, "WEBP", quality=90)
    if os.path.getsize(path) > MAX_WALLPAPER_BYTES:
        os.remove(path)
        raise AssetError("wallpaper exceeds 1.5 MB at WebP q90; "
                         "simplify the art")
    written.append(path)
    thumb = wallpaper.resize(THUMB_SIZE, Image.LANCZOS)
    thumb_path = os.path.join(base, "wallpapers", "thumbnails",
                              name + ".webp")
    os.makedirs(os.path.dirname(thumb_path), exist_ok=True)
    thumb.save(thumb_path, "WEBP", quality=90)
    written.append(thumb_path)
    written.append("mean luminance %.1f%%" % (luminance * 100))
    return written


# ----------------------------------------------------------------- self-test

FAKE_SVG = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"
    fill="none" stroke="currentColor" stroke-width="2"
    stroke-linecap="round" stroke-linejoin="round">
  <path d="M4 14c2-4 6-6 8-6s6 2 8 6"/>
  <circle cx="12" cy="17" r="2"/>
  <line x1="12" y1="3" x2="12" y2="6"/>
  <polyline points="5 20 12 22 19 20"/>
  <rect x="3" y="3" width="4" height="4" rx="1"/>
</svg>
"""


def self_test():
    require_pillow()
    checks = []

    def check(label, condition):
        checks.append((label, bool(condition)))
        if not condition:
            raise AssetError("self-test failed: " + label)

    with tempfile.TemporaryDirectory() as root:
        for module in ("apps/music", "launcher", "packs/icons",
                       "packs/wallpapers"):
            os.makedirs(os.path.join(root, module, "src", "main", "res"))
        inputs = os.path.join(root, "inputs")
        os.makedirs(inputs)

        # PNG app icon: white ring glyph in the middle 50%.
        icon = Image.new("RGBA", (1024, 1024), (0, 0, 0, 255))
        draw = ImageDraw.Draw(icon)
        draw.ellipse([262, 262, 762, 762], outline=(242, 242, 242, 255),
                     width=48)
        icon_path = os.path.join(inputs, "music.png")
        icon.save(icon_path)
        cmd_app_icon(root, icon_path, "apps/music")
        res = os.path.join(root, "apps/music/src/main/res")
        for density, size in DENSITIES:
            path = os.path.join(res, "mipmap-" + density,
                                "ic_launcher_foreground.webp")
            check("foreground %s" % density,
                  Image.open(path).size == (size, size))
            check("monochrome %s" % density, os.path.exists(os.path.join(
                res, "mipmap-" + density, "ic_launcher_monochrome.webp")))
        store = os.path.join(root, "apps/music/store/icon-512.png")
        check("store icon 512", Image.open(store).size == (512, 512))
        with open(os.path.join(res, "mipmap-anydpi-v26/ic_launcher.xml")) as f:
            check("adaptive icon points at mipmap", "@mipmap/" in f.read())

        # Oversized glyph is refused.
        big = Image.new("RGBA", (1024, 1024), (0, 0, 0, 255))
        ImageDraw.Draw(big).ellipse([40, 40, 984, 984],
                                    outline=(255, 255, 255, 255), width=40)
        big_path = os.path.join(inputs, "big.png")
        big.save(big_path)
        try:
            cmd_app_icon(root, big_path, "apps/music")
            check("oversized glyph refused", False)
        except AssetError:
            check("oversized glyph refused", True)

        # SVG app icon: vector layers, webp layers removed.
        svg_path = os.path.join(inputs, "music.svg")
        with open(svg_path, "w") as handle:
            handle.write(FAKE_SVG)
        cmd_app_icon(root, svg_path, "apps/music")
        with open(os.path.join(res, "drawable/ic_launcher_foreground.xml")) as f:
            vector = f.read()
        check("vector foreground", "<vector" in vector and "M4 14" in vector)
        check("webp foreground removed", not os.path.exists(os.path.join(
            res, "mipmap-xxxhdpi/ic_launcher_foreground.webp")))
        check("store icon from svg", Image.open(store).size == (512, 512))

        # Unsupported SVG element is refused.
        bad_path = os.path.join(inputs, "bad.svg")
        with open(bad_path, "w") as handle:
            handle.write('<svg viewBox="0 0 24 24"><polygon '
                         'points="1,1 2,2 3,1"/></svg>')
        try:
            parse_svg(bad_path)
            check("polygon refused", False)
        except AssetError:
            check("polygon refused", True)

        # Pack icons, both kinds.
        cmd_pack_icon(root, svg_path, "phone")
        pack_res = os.path.join(root, "packs/icons/src/main/res")
        check("pack vector", os.path.exists(
            os.path.join(pack_res, "drawable/ic_pack_phone.xml")))
        cmd_pack_icon(root, icon_path, "messages")
        pack_png = os.path.join(pack_res,
                                "drawable-xxxhdpi/ic_pack_messages.png")
        check("pack png 192", Image.open(pack_png).size == (192, 192))

        # Wallpaper: dark art passes, bright art is refused.
        dark = Image.new("RGB", (900, 1950), (0, 0, 0))
        draw = ImageDraw.Draw(dark)
        draw.line([(0, 1400), (900, 1350)], fill=(120, 120, 125), width=6)
        dark_path = os.path.join(inputs, "still-sea.png")
        dark.save(dark_path)
        cmd_wallpaper(root, dark_path, "still-sea", "launcher")
        assets = os.path.join(root, "launcher/src/main/assets/wallpapers")
        check("wallpaper size", Image.open(os.path.join(
            assets, "still-sea.webp")).size == WALLPAPER_SIZE)
        check("thumbnail size", Image.open(os.path.join(
            assets, "thumbnails/still-sea.webp")).size == THUMB_SIZE)
        cmd_wallpaper(root, dark_path, "still-sea", "pack")
        check("pack wallpaper", os.path.exists(os.path.join(
            root, "packs/wallpapers/src/main/assets/wallpapers",
            "still-sea.webp")))
        bright_path = os.path.join(inputs, "bright.png")
        Image.new("RGB", (900, 1950), (200, 200, 200)).save(bright_path)
        try:
            cmd_wallpaper(root, bright_path, "bright", "launcher")
            check("bright wallpaper refused", False)
        except AssetError:
            check("bright wallpaper refused", True)

    print("self-test: %d checks passed" % len(checks))
    return 0


def main(argv=None):
    parser = argparse.ArgumentParser(
        description="Turn Gemini output into Android resources "
                    "(docs/ASSETS.md section 5).")
    parser.add_argument("--self-test", action="store_true",
                        help="generate fake inputs and check the outputs")
    sub = parser.add_subparsers(dest="command")

    app = sub.add_parser("app-icon", help="adaptive icon for a module")
    app.add_argument("source", help="1024px PNG or Lucide-subset SVG")
    app.add_argument("--module", required=True,
                     help="module path, e.g. apps/music or launcher")

    pack = sub.add_parser("pack-icon", help="one icon-pack drawable")
    pack.add_argument("source", help="PNG or Lucide-subset SVG")
    pack.add_argument("--name", required=True, help="e.g. phone")

    wall = sub.add_parser("wallpaper", help="1440x3120 wallpaper + thumb")
    wall.add_argument("source", help="portrait PNG")
    wall.add_argument("--name", required=True, help="e.g. still-sea")
    wall.add_argument("--bundle", choices=("launcher", "pack"),
                      default="pack")

    args = parser.parse_args(argv)
    try:
        if args.self_test:
            return self_test()
        if args.command == "app-icon":
            written = cmd_app_icon(REPO_ROOT, args.source, args.module)
        elif args.command == "pack-icon":
            written = cmd_pack_icon(REPO_ROOT, args.source, args.name)
        elif args.command == "wallpaper":
            written = cmd_wallpaper(REPO_ROOT, args.source, args.name,
                                    args.bundle)
        else:
            parser.print_help()
            return 2
    except AssetError as error:
        print("import-assets: %s" % error, file=sys.stderr)
        return 1
    except FileNotFoundError as error:
        print("import-assets: no such file: %s" % error.filename,
              file=sys.stderr)
        return 1
    for line in written:
        print(os.path.relpath(line, REPO_ROOT)
              if line.startswith(REPO_ROOT) else line)
    return 0


if __name__ == "__main__":
    sys.exit(main())
