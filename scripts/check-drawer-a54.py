#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Pourya FA
"""Run one H7 pass on a foreground QA desktop. See docs/testing/h7-drawer-a54.md."""

import argparse
import re
import subprocess
import time
import xml.etree.ElementTree as ET

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("serial")
parser.add_argument("variant", choices=["qabase", "qapatch"])
args = parser.parse_args()
package = "app.nagisumi.home." + args.variant
component = package + "/app.nagisumi.home.MainActivity"


def adb(*command):
    return subprocess.check_output(["adb", "-s", args.serial, *command], timeout=25).decode()


def require(ok, message):
    if not ok:
        raise SystemExit(message)


def focus():
    require(component + "}" in adb("shell", "dumpsys window | grep mCurrentFocus"),
            "Expected the selected QA desktop in the foreground.")


def gesture(*command):
    focus()
    adb("shell", "input", *command)
    time.sleep(1.45)
    focus()


def check_screen(opened, keyboard=False, query=""):
    focus()
    # Keep the hierarchy in memory. Never log app names, keyboard suggestions or screen contents.
    raw = adb("exec-out", "uiautomator", "dump", "/dev/tty")
    start, end = raw.find("<?xml"), raw.find("</hierarchy>")
    require(0 <= start < end, "Could not read the accessibility tree.")
    tree = ET.fromstring(raw[start:end + len("</hierarchy>")])
    nodes = [n for n in tree.iter("node") if n.get("package") == package]
    fields = [n for n in nodes if n.get("class") == "android.widget.EditText"]
    require(nodes and len(fields) == int(opened), "Unexpected drawer state.")
    index = [n for n in nodes if n.get("content-desc") == "Jump to letter"]
    require(len(index) == int(opened and not query), "Unexpected app index visibility.")
    if opened:
        require(fields[0].get("text") == query, "Unexpected search text.")
    ime = adb("shell", "dumpsys input_method | grep mInputShown")
    require("mInputShown=" + str(keyboard).lower() in ime, "Unexpected keyboard state.")
    return fields[0] if opened else None


def measure(label, *command):
    adb("shell", "dumpsys", "gfxinfo", package, "reset")
    gesture(*command)
    stats = adb("shell", "dumpsys", "gfxinfo", package)
    keys = ["Total frames rendered", "Number Frame deadline missed",
            "50th percentile", "90th percentile", "95th percentile", "99th percentile"]
    values = []
    for key in keys:
        match = re.search(r"^" + key + r": (\d+)", stats, re.M)
        require(match, "Missing gfxinfo counter " + key)
        values.append(int(match[1]))
    require(values[0] > 0, "No frames recorded for " + label)
    print(label, *values, flush=True)


require(adb("shell", "getprop", "ro.product.model").strip() == "SM-A546E", "Expected A54.")
require(adb("shell", "wm", "size").strip() == "Physical size: 1080x2340", "Check screen size.")
home = adb("shell", "cmd role get-role-holders android.app.role.HOME").strip()
require(home == "app.nagisumi.home",
        "Expected the unchanged Nagisumi release Home role.")
check_screen(False)
print("gesture frames missed p50_ms p90_ms p95_ms p99_ms")
up = ("swipe", "540", "1700", "540", "500", "350")
measure("open", *up)
check_screen(True)
measure("back", "keyevent", "BACK")
check_screen(False)
for label, query in [("filled", "Zzqa742"), ("blank", "")]:
    gesture(*up)
    field = check_screen(True)
    left, top, right, bottom = map(int, re.findall(r"\d+", field.get("bounds")))
    gesture("tap", str((left + right) // 2), str((top + bottom) // 2))
    check_screen(True, True)
    if query:
        gesture("text", query)
        check_screen(True, True, query)
    measure(label, "swipe", "540", "610", "540", "1760", "400")
    check_screen(False)
gesture(*up)
check_screen(True)
gesture("keyevent", "BACK")
check_screen(False)
