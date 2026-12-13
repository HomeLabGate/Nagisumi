# Assets: icons and wallpapers (made with Gemini)

The owner generates art with Gemini; the agent only imports, resizes and wires it. Raw Gemini
output goes into `assets/raw/` (git-ignored); processed files are committed into the right module.

> **Phase 7 handoff:** The [Modern and Traditional wallpaper packs](../design/wallpaper-packs/README.md) already contain finished wallpapers, thumbnails and matching pack icons. Reuse them for task 097; the generation prompts below are for new art. These pack icons are not a replacement for the suite-wide app icons.

## 1. Style rules for all art

True black `#000000` background, white / light-grey only (`#F2F2F2`, `#9A9A9E`), optional very
subtle frosted-glass highlight, no colour (except the Like pink or Danger red if meaningful), no
text, no gradients other than soft glass sheen, clean geometric line work, generous empty space.

## 2. App icons (suite apps + launcher)

For the Ink suite, keep the owner's approved warm-ivory brush silhouettes and restore Home from the
original vector. The older line-art examples below still apply to utility and fallback icons. See
the [Ink overview](../design/icon-packs/ink/README.md) and the
[design signature](design/POURYA_DESIGN_SIGNATURE.md).

| Item | Spec |
| --- | --- |
| Generate at | 1024 × 1024 px PNG, glyph centred, background pure `#000000` |
| Foreground layer | 432 × 432 px (108 dp @ xxxhdpi), transparent, glyph inside the central 264 px (66 dp safe zone) |
| Background layer | solid `#000000` (vector `ic_launcher_background.xml`) |
| Monochrome layer | same glyph, white on transparent, holes are transparent (never filled) |
| Play/F-Droid | 512 × 512 px PNG full icon |
| Glyph | single white line glyph, 2 px stroke at 24 px grid (≈ 36 px at 432), round caps and joins |

Prefer **SVG** for glyphs: ask Gemini (text model) for SVG code on a 24 × 24 Lucide-style grid, then
`scripts/import-assets.py` converts SVG → Android vector drawable. Use raster only when you want a
glass or 3D look.

### Gemini prompt template (raster app icon)

```
Minimal app icon glyph for "<APP NAME>", representing <IDEA>.
A single continuous white line drawing, 2-pixel-equivalent stroke weight, rounded caps,
centred on a pure black (#000000) square background, occupying the middle 60% of the canvas.
Flat, no text, no colour, no gradient, no shadow, no border, no 3D. Style: monochrome line icon
like Lucide or SF Symbols, calm and precise. 1024x1024.
```

### Gemini prompt template (SVG glyph)

```
Write a single SVG icon, viewBox="0 0 24 24", fill="none", stroke="currentColor",
stroke-width="2", stroke-linecap="round", stroke-linejoin="round", in the style of Lucide icons.
Subject: <IDEA>. Use only <path>, <circle>, <rect>, <line>, <polyline>. No text, no fills.
Return only the SVG code.
```

Ideas per app: Home (a squircle with a small dot, the Nagisumi mark: calm wave over an ink drop),
Feed (vertical card stack with play triangle), Gallery (mountain in a frame), Music (eighth note in
a circle), Player (play triangle in a rounded rectangle), Files (folder outline), Notes (page with
three lines and a pen), Office (document with grid), Nearby (two arcs facing each other),
Voice (microphone with a droplet, from Dewtype's droplet mark), Icons pack (four squircles),
Wallpapers (stacked frames).

## 3. Icon pack (`:packs:icons`, ADW/Nova format)

| Item | Spec |
| --- | --- |
| Per app icon | 192 × 192 px PNG (xxxhdpi), white glyph on black squircle, or vector drawable |
| Mapping | `res/xml/appfilter.xml`: `<item component="ComponentInfo{pkg/activity}" drawable="name"/>` |
| Coverage | start with the 60 most common apps on the owner's phone + all suite apps |
| Fallback | `iconback` black squircle + `iconmask` + `iconscale 0.7` for unthemed apps |

Gemini batch prompt (consistent set):

```
Create a consistent set of minimal monochrome app icons, one per item, same style for all:
white 2px line glyph centred on a pure black rounded-square (squircle) tile, no text, no colour.
Items: <Phone>, <Messages>, <Camera>, <Clock>, <Calculator>, <Calendar>, <Maps>, <Browser>,
<Settings>, <Contacts>, <Weather>, <Mail>. Output each as a separate 1024x1024 image.
```

## 4. Wallpapers (`:packs:wallpapers` and a few bundled in the launcher)

| Item | Spec |
| --- | --- |
| Generate at | 9:16 portrait, then upscale/crop to **1440 × 3120 px** (A54 is 1080 × 2340, 19.5:9) |
| Safe area | keep the subject in the lower 60% (clock sits top-left) and away from the dock (bottom 220 px) |
| Format | WebP quality 90, ≤ 1.5 MB each; plus a 360 × 780 thumbnail |
| Brightness | mean luminance ≤ 12% so true black dominates (OLED, legible white text) |
| Count | pack v1: 12 wallpapers; launcher bundles 3 |

Gemini prompt template:

```
Phone wallpaper, portrait 9:16, mostly pure black (#000000) background for an OLED screen.
<SUBJECT, e.g. "a calm windless sea at night, a single thin silver horizon line, faint ink mist">.
Subject in the lower half of the image, the upper 40% nearly empty black.
Monochrome silver and grey only, subtle frosted-glass light, very dark overall, minimal, serene,
high detail, no text, no people, no logos, no watermark.
```

Theme ideas: still sea (凪 *nagi*), ink drop spreading in water (墨 *sumi*), frosted glass ripples,
moonlit mountain ridge line, rain on dark glass, single feather, orbit lines, sand dune ridge,
smoke ribbon, bamboo silhouette, night city through fog, abstract liquid glass blobs.

## 5. Import pipeline

`scripts/import-assets.py` (task 093, Python 3 + Pillow only) does: SVG → vector drawable; PNG →
adaptive foreground (432 px, safe-zone check) + monochrome + 512 px store icon; wallpapers →
1440 × 3120 WebP + thumbnail + luminance check. It refuses files that break the rules and prints
why. Raw input stays in `assets/raw/` (git-ignored); run it from the repo root:

```bash
# App icon for a module (PNG: WebP layers per density in mipmap-*;
# SVG: vector layers in drawable/, glyph scaled into the 66 dp safe zone).
# Either way it rewrites mipmap-anydpi-v26/ic_launcher.xml to match and
# writes <module>/store/icon-512.png.
python3 scripts/import-assets.py app-icon assets/raw/music.png --module apps/music
python3 scripts/import-assets.py app-icon assets/raw/music.svg --module apps/music

# One icon-pack drawable (192 px PNG or 48 dp vector under packs/icons);
# prints the appfilter.xml line to add for it.
python3 scripts/import-assets.py pack-icon assets/raw/phone.svg --name phone

# Wallpaper (1440 × 3120 WebP q90 cover-crop + 360 × 780 thumbnail under
# assets/wallpapers/ + assets/wallpapers/thumbnails/; refuses mean
# luminance over 12% or a file over 1.5 MB).
python3 scripts/import-assets.py wallpaper assets/raw/still-sea.png --name still-sea --bundle pack
python3 scripts/import-assets.py wallpaper assets/raw/still-sea.png --name still-sea --bundle launcher

python3 scripts/import-assets.py --self-test   # fake inputs in a temp dir
```

SVG input is the Lucide subset only (`path`, `circle`, `rect`, `line`, `polyline` with stroke
attributes, 24 × 24 viewBox); other elements, transforms and colours other than hex/`currentColor`
are refused. A PNG app icon's glyph bounding box must fit the central 66 dp of the 108 dp canvas
(the middle ~61%), or the import is refused — regenerate with the glyph smaller.
