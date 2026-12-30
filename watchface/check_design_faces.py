#!/usr/bin/env python3
"""Rebuilds one face's screens from the finished file and compares them with the drawing.

Usage: check_design_faces.py TOOLKIT_FOLDER PROJECT_FOLDER FACE_FILE SHEET_PNG
"""
import json
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageStat

from face_file import read_face
from make_design_faces import W, H
from make_ride_face import on_watch

# slot, number sent by the app. None means nothing is sent before the ride.
EXAMPLES = [(3, 19), (8, 900), (10, 200), (11, 50), (16, 250), (6, 100), (13, 150), (19, 20), (30, 0), (0, 0)]
ROUNDING, MAX_WRONG = 8, 0.001


def screen(face, background, lists, slot, distance, second):
    """Puts the pictures where the watch does: turn layers, movement, clock, distance, then the unit."""
    lists = list(lists)
    im = background.copy()
    for box in face["layers"]:
        im.alpha_composite(lists.pop(0)[slot], (box[0], box[1]))
    if face["anim"]:
        im.alpha_composite(lists.pop(0)[second], tuple(face["anim"][:2]))
    clock, spec = face["clock"], face["number"]
    hours, minutes, digits, units = lists
    for x, items, c in ((-2.5, hours, 1), (-1.5, hours, 0), (.5, minutes, 4), (1.5, minutes, 5)):
        im.alpha_composite(items[c], (round(clock["cx"] + x * clock["cw"]), clock["y"]))
    text = str(distance)
    for i, c in enumerate(text):
        im.alpha_composite(digits[int(c)], (spec["cx"] - len(text) * spec["cw"] // 2 + i * spec["cw"], spec["y"]))
    im.alpha_composite(units[slot], tuple(face["unit"][:2]))
    return im


def wrong_share(a, b):
    """The share of pixels that differ by more than the watch's own rounding to 16-bit colour."""
    bands = ImageChops.difference(a.convert("RGB"), b.convert("RGB")).split()
    most = ImageChops.lighter(ImageChops.lighter(*bands[:2]), bands[2])
    return ImageStat.Stat(most.point(lambda v: 1 if v > ROUNDING else 0)).mean[0]


def source(project):
    """The same lists, read from the project's own pictures."""
    import xml.etree.ElementTree as ET
    root = ET.parse(next(project.glob("*.fprj"))).getroot()
    load = lambda name: Image.open(project / "images" / name).convert("RGBA")
    background, lists = None, []
    for widget in root.iter("Widget"):
        if widget.get("Shape") == "30":
            background = load(widget.get("Bitmap"))
        else:
            lists.append([load(name.split(":")[-1]) for name in widget.get("BitmapList").split("|")])
    return background, lists


def main():
    toolkit, project, path, out = sys.argv[1], Path(sys.argv[2]), sys.argv[3], sys.argv[4]
    face = json.loads((project / "layout.json").read_text())
    built, drawn = read_face(toolkit, path), source(project)
    if [len(i) for i in built[1]] != [len(i) for i in drawn[1]]:
        sys.exit(f"{face['id']}: the lists differ from the project")
    sheet, worst = Image.new("RGB", ((W + 10) * len(EXAMPLES), H + 10), (110, 110, 110)), 0
    for n, (slot, distance) in enumerate(EXAMPLES):
        a, b = (screen(face, *parts, slot, distance, n) for parts in (built, drawn))
        worst = max(worst, wrong_share(a, b))
        sheet.paste(on_watch(a), (n * (W + 10), 5))
    sheet.resize((sheet.width * 2 // 5, sheet.height * 2 // 5), Image.LANCZOS).save(out)
    if worst > MAX_WRONG:
        sys.exit(f"{face['id']}: the finished file looks different in {worst:.2%} of the pixels")
    print(f"{face['id']}: {Path(path).stat().st_size // 1024} KB, {worst:.3%} of pixels differ")


if __name__ == "__main__":
    main()
