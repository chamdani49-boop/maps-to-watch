#!/usr/bin/env python3
"""Turns the designs in app/src/main/assets/ui/designs.js into Mi Create projects for the Redmi Watch 5 Lite.

Chrome draws every layer, so the watch face looks the same as the app's preview. Night road is not made here: it is
NavNight, from make_night_face.py. After compiling, always run xiaomi_bin_fixer.py and builder/set_id.py on the result.
Usage: make_design_faces.py OUTPUT_FOLDER
"""
import base64
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image, ImageChops

from make_face import DEVICE_TYPE, H, HERE, PREVIEW, PREVIEW_COLOURS, W, WEATHER_SLOTS

CHROME = os.environ.get("CHROME", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome")
UI = HERE.parent / "app/src/main/assets/ui"
SHARED_COLOURS, ALPHA_STEP = 240, 17
# Chrome draws the same gradient a tiny bit differently in a small picture. Smaller changes than this are ignored.
NOISE = 6
# Xiaomi weather number -> (turn, stage). Keep in step with Direction.java.
SLOTS = {12: ("straight", "close"), 11: ("left", "close"), 10: ("right", "close"), 16: ("slight_left", "close"),
         17: ("slight_right", "close"), 6: ("u_turn", "close"), 13: ("roundabout", "close"), 19: ("arrive", "close"),
         20: ("unknown", "close"), 7: ("left", "ahead"), 8: ("right", "ahead"), 14: ("slight_left", "ahead"),
         15: ("slight_right", "ahead"), 1: ("straight", "far"), 2: ("left", "far"), 3: ("right", "far"),
         4: ("slight_left", "far"), 5: ("slight_right", "far"), 9: ("u_turn", "far"), 18: ("roundabout", "far"),
         29: ("unknown", "far"), 30: ("go", "")}
UNITS = {"close": "metres", "ahead": "metres", "far": "km", "": "go"}
SHARED = {"Alpha": "255", "Visible_Src": "0"}


def slot_key(slot):
    turn, stage = SLOTS.get(slot, ("idle", ""))
    return f"{turn}_{stage}" if stage else turn


def unit_key(slot):
    return UNITS[SLOTS[slot][1]] if slot in SLOTS else "idle"


def export():
    """Every design's layers, drawn by Chrome."""
    page = f"""<!DOCTYPE html><meta charset="utf-8"><link rel="stylesheet" href="{(UI / 'fonts.css').as_uri()}">
<script src="{(UI / 'designs.js').as_uri()}"></script><pre id="out"></pre><script>
Designs.loadFonts().then(() => {{ document.getElementById('out').textContent = 'BEGIN' + JSON.stringify(
Designs.LIST.filter(d => !d.face.ready).map(d => Designs.faceParts(d.id))) + 'END'; }});</script>"""
    with tempfile.TemporaryDirectory() as folder:
        source = Path(folder) / "export.html"
        source.write_text(page, encoding="utf-8")
        dom = subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--allow-file-access-from-files", f"--user-data-dir={folder}/p",
                              "--virtual-time-budget=20000", "--dump-dom", source.as_uri()], capture_output=True, text=True, timeout=110, check=True).stdout
    found = re.search(r"BEGIN(\[.*\])END", dom, re.S)
    if not found:
        sys.exit("Chrome did not draw the designs")
    return json.loads(found.group(1))


def decode(url):
    return Image.open(io.BytesIO(base64.b64decode(url.split(",", 1)[1]))).convert("RGBA")


def share_colours(pictures):
    """One set of colours for the background and every layer, so no seam shows where a layer starts."""
    width = max(im.width for im in pictures.values())
    sheet = Image.new("RGB", (width, sum(im.height for im in pictures.values())))
    y = 0
    for im in pictures.values():
        sheet.paste(im.convert("RGB"), (0, y))
        y += im.height
    sheet = sheet.quantize(SHARED_COLOURS, dither=Image.Dither.NONE).convert("RGBA")
    out, y = {}, 0
    for name, im in pictures.items():
        out[name] = sheet.crop((0, y, im.width, y + im.height))
        y += im.height
    return out


def only_changes(im, drawn, background, box, solid=None):
    """im without the parts where its drawing equals the background's. The solid area stays, to cover what is below it."""
    under = background.crop((box[0], box[1], box[0] + box[2], box[1] + box[3]))
    bands = ImageChops.difference(drawn.convert("RGB"), under.convert("RGB")).split()
    mask = ImageChops.lighter(ImageChops.lighter(*bands[:2]), bands[2]).point(lambda v: 255 if v > NOISE else 0)
    if solid:
        mask.paste(255, (solid[0] - box[0], solid[1] - box[1], solid[0] - box[0] + solid[2], solid[1] - box[1] + solid[3]))
    out = Image.new("RGBA", im.size, (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


def digit(im, colour):
    """One colour with a few steps of transparency, so digits have clean edges on any background."""
    alpha = im.getchannel("A").point(lambda v: round(v / ALPHA_STEP) * ALPHA_STEP)
    out = Image.new("RGBA", im.size, colour)
    out.putalpha(alpha)
    clear = Image.new("RGBA", im.size, (0, 0, 0, 0))
    return Image.composite(out, clear, alpha.point(lambda v: 255 if v else 0))


def picture_list(screen, name, source, files, box):
    ET.SubElement(screen, "Widget", Shape="31", Name=name, X=str(box[0]), Y=str(box[1]), Width=str(box[2]), Height=str(box[3]),
                  Index_Src=source, DefaultIndex="0", Alignment="0", Spacing="0", Blanking="0",
                  BitmapList="|".join(f"({i}):{f}" for i, f in enumerate(files)), **SHARED)


def number(screen, images, pictures, name, source, spec, left, digits, kind, extra):
    if left < 0 or left + digits * spec["cw"] > W:
        sys.exit(f"{name} runs off the screen")
    files = []
    for i in [*range(10), *extra]:
        files.append(f"{name}_{len(files)}.png")
        digit(pictures[f"{kind}_{i}"], spec["c"]).save(images / files[-1])
    is_distance = source == "2031"
    ET.SubElement(screen, "Widget", Shape="32", Name=name, X=str(round(left)), Y=str(spec["y"]), Width=str(spec["cw"] * digits),
                  Height=str(spec["ch"]), Value_Src=source, Digits=str(digits), Alignment="1" if is_distance else "0",
                  Blanking="1" if is_distance else "0", Spacing="0", BitmapList="|".join(files), **SHARED)


def compose(face, parts, slot, distance, second=8):
    """The screen as the watch builds it."""
    im = parts["background"].copy()
    for i, box in enumerate(face["layers"]):
        im.alpha_composite(parts[f"layer{i}_{slot_key(slot)}"], (box[0], box[1]))
    if face["anim"]:
        im.alpha_composite(parts[f"anim_{second}"], tuple(face["anim"][:2]))
    clock, spec = face["clock"], face["number"]
    for x, c in zip((-2.5, -1.5, .5, 1.5), "1045"):
        im.alpha_composite(digit(parts[f"clock_{c}"], clock["c"]), (round(clock["cx"] + x * clock["cw"]), clock["y"]))
    text = str(distance)
    for i, c in enumerate(text):
        im.alpha_composite(digit(parts[f"number_{c}"], spec["c"]), (spec["cx"] - len(text) * spec["cw"] // 2 + i * spec["cw"], spec["y"]))
    im.alpha_composite(parts[f"unit_{unit_key(slot)}"], tuple(face["unit"][:2]))
    return im


def make(face, folder):
    raw = {name: decode(url) for name, url in face["pictures"].items()}
    glyphs = {n: im for n, im in raw.items() if n.startswith(("number_", "clock_"))}
    parts = share_colours({n: im for n, im in raw.items() if n not in glyphs})
    boxes = {f"layer{i}": box for i, box in enumerate(face["layers"])} | {"anim": face["anim"], "unit": face["unit"]}
    for name, im in parts.items():
        if name != "background":
            solid = face["patch"] if name in ("unit_go", "unit_idle") else None
            parts[name] = only_changes(im, raw[name], raw["background"], boxes[name.split("_")[0]], solid)
    parts |= glyphs

    images = folder / "images"
    images.mkdir(parents=True, exist_ok=True)
    for old in images.glob("*.png"):
        old.unlink()
    saved = {}

    def save(name):
        """The same picture is stored once, however many turns use it."""
        key = parts[name].tobytes() + bytes(str(parts[name].size), "ascii")
        if key not in saved:
            saved[key] = f"{name}.png"
            parts[name].save(images / saved[key])
        return saved[key]

    root = ET.Element("FaceProject", DeviceType=DEVICE_TYPE, Id="")
    screen = ET.SubElement(root, "Screen", Title=face["name"], Bitmap="preview.png")
    ET.SubElement(screen, "Widget", Shape="30", Name="background", Bitmap=save("background"), X="0", Y="0", Width=str(W), Height=str(H), **SHARED)
    for i, box in enumerate(face["layers"]):
        saved.clear()
        picture_list(screen, f"layer{i}", "3031", [save(f"layer{i}_{slot_key(s)}") for s in range(WEATHER_SLOTS)], box)
    if face["anim"]:
        picture_list(screen, "anim", "1911", [save(f"anim_{i}") for i in range(10)], face["anim"])
    clock, spec = face["clock"], face["number"]
    number(screen, images, parts, "hour", "0811", clock, clock["cx"] - 2.5 * clock["cw"], 2, "clock", [0])
    number(screen, images, parts, "minute", "1011", clock, clock["cx"] + .5 * clock["cw"], 2, "clock", [0])
    number(screen, images, parts, "distance", "2031", spec, spec["cx"] - 2 * spec["cw"], 4, "number", [10, 11])
    picture_list(screen, "unit", "3031", [save(f"unit_{unit_key(s)}") for s in range(WEATHER_SLOTS)], face["unit"])
    compose(face, parts, 10, 200).convert("RGB").resize(PREVIEW, Image.LANCZOS).quantize(
        PREVIEW_COLOURS, dither=Image.Dither.NONE).save(images / "preview.png")
    ET.indent(root)
    ET.ElementTree(root).write(folder / f"{face['id']}.fprj", encoding="utf-8", xml_declaration=True)
    layout = {k: face[k] for k in ("id", "layers", "anim", "unit", "number", "clock")}
    (folder / "layout.json").write_text(json.dumps(layout))


def main():
    out = Path(sys.argv[1])
    for face in export():
        make(face, out / face["id"])
        print("drawn", face["id"])


if __name__ == "__main__":
    main()
