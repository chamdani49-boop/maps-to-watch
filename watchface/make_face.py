#!/usr/bin/env python3
"""Draws the navigation watch face and writes it as Mi Create projects for the Redmi Watch 5 Lite.

NavSimple has only the time and distance, to test the watch safely. NavFace adds the arrows.
The watch restarts when a face breaks these rules, found by github.com/n35tef/redmi-watch5lite-claude-faces:
only the background is a single image, number lists have 11 images, temperature has 12, and the images
of one list share one palette.
"""
import math
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).parent
DEVICE_TYPE = "3652"
W, H = 410, 502
PREVIEW = (244, 298)
FONT = "/System/Library/Fonts/Supplemental/Arial Bold.ttf"
DRAWN, ARROW, SCALE = 210, 160, 4
GREEN, WHITE, GREY = (60, 230, 120, 255), (255, 255, 255, 255), (150, 150, 150, 255)
WEATHER_SLOTS = 34
LIST_COLOURS, PREVIEW_COLOURS = 64, 16
# Xiaomi weather number -> picture. Keep in step with Direction.java.
PICTURES = {12: "straight", 11: "left", 10: "right", 16: "slight_left", 17: "slight_right",
            6: "u_turn", 13: "roundabout", 19: "arrive", 20: "unknown"}


def save_list(pictures, folder):
    """Saves the images of one list with one shared palette. The face is black, so they are flattened onto black."""
    sheet = Image.new("RGB", (sum(im.width for im in pictures.values()), max(im.height for im in pictures.values())))
    x = 0
    for im in pictures.values():
        sheet.paste(im, (x, 0), im.getchannel("A"))
        x += im.width
    sheet = sheet.quantize(LIST_COLOURS, dither=Image.Dither.NONE).convert("RGBA")
    x = 0
    for name, im in pictures.items():
        sheet.crop((x, 0, x + im.width, im.height)).save(folder / name)
        x += im.width


def font(size):
    return ImageFont.truetype(FONT, size)


def line(d, points, width=24):
    pts = [(x * SCALE, y * SCALE) for x, y in points]
    d.line(pts, fill=GREEN, width=width * SCALE, joint="curve")
    for x, y in pts:
        r = width * SCALE / 2
        d.ellipse((x - r, y - r, x + r, y + r), fill=GREEN)


def head(d, x, y, degrees, size=44):
    """Triangle whose tip points up at 0 degrees, turning clockwise."""
    a = math.radians(degrees)
    corners = [(0, -size), (size, size * 0.6), (-size, size * 0.6)]
    d.polygon([((x + cx * math.cos(a) - cy * math.sin(a)) * SCALE,
                (y + cx * math.sin(a) + cy * math.cos(a)) * SCALE) for cx, cy in corners], fill=GREEN)


def picture(name):
    im = Image.new("RGBA", (DRAWN * SCALE, DRAWN * SCALE), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if name == "straight":
        line(d, [(105, 185), (105, 75)]); head(d, 105, 58, 0)
    elif name in ("left", "right"):
        line(d, [(60, 185), (60, 80), (130, 80)]); head(d, 148, 80, 90)
    elif name in ("slight_left", "slight_right"):
        line(d, [(80, 185), (80, 120), (128, 72)]); head(d, 140, 60, 45)
    elif name == "u_turn":
        line(d, [(150, 185), (150, 85)]); line(d, [(60, 85), (60, 130)])
        d.arc([c * SCALE for c in (48, 28, 162, 142)], 180, 360, fill=GREEN, width=24 * SCALE)
        head(d, 60, 145, 180)
    elif name == "roundabout":
        d.arc([c * SCALE for c in (45, 45, 165, 165)], 300, 210, fill=GREEN, width=22 * SCALE)
        head(d, 60, 72, 30, 36)
    elif name == "arrive":
        d.ellipse([c * SCALE for c in (50, 15, 160, 125)], fill=GREEN)
        d.polygon([(x * SCALE, y * SCALE) for x, y in ((56, 92), (154, 92), (105, 195))], fill=GREEN)
        d.ellipse([c * SCALE for c in (83, 48, 127, 92)], fill=(0, 0, 0, 255))
    elif name == "unknown":
        d.text((105 * SCALE, 105 * SCALE), "?", font=font(170 * SCALE), fill=GREEN, anchor="mm")
    else:
        d.ellipse([c * SCALE for c in (95, 95, 115, 115)], fill=GREY)
    im = im.resize((ARROW, ARROW), Image.LANCZOS)
    return im.transpose(Image.FLIP_LEFT_RIGHT) if name in ("left", "slight_left") else im


def glyph(text, size, box, colour):
    im = Image.new("RGBA", box, (0, 0, 0, 0))
    ImageDraw.Draw(im).text((box[0] / 2, box[1] / 2), text, font=font(size), fill=colour, anchor="mm")
    return im


def make(project, has_arrows):
    images = HERE / project / "images"
    images.mkdir(parents=True, exist_ok=True)
    for old in images.glob("*.png"):
        old.unlink()
    background = Image.new("RGBA", (W, H), (0, 0, 0, 255))
    d = ImageDraw.Draw(background)
    d.text((W / 2, 58), ":", font=font(48), fill=GREY, anchor="mm")
    d.text((W / 2, 455), "metres", font=font(30), fill=GREY, anchor="mm")
    save_list({"background.png": background}, images)
    preview = background.copy()

    root = ET.Element("FaceProject", DeviceType=DEVICE_TYPE, Id="")
    screen = ET.SubElement(root, "Screen", Title=project, Bitmap="preview.png")
    shared = {"Alpha": "255", "Visible_Src": "0"}
    ET.SubElement(screen, "Widget", Shape="30", Name="background", Bitmap="background.png",
                  X="0", Y="0", Width=str(W), Height=str(H), **shared)

    if has_arrows:
        names = {slot: PICTURES.get(slot, "idle") for slot in range(WEATHER_SLOTS)}
        save_list({f"turn_{name}.png": picture(name) for name in sorted(set(names.values()))}, images)
        x, y = (W - ARROW) // 2, 128
        ET.SubElement(screen, "Widget", Shape="31", Name="turn", X=str(x), Y=str(y), Width=str(ARROW),
                      Height=str(ARROW), Index_Src="3031", DefaultIndex="0", Alignment="0", Spacing="0", Blanking="0",
                      BitmapList="|".join(f"({slot}):turn_{name}.png" for slot, name in names.items()), **shared)
        preview.alpha_composite(picture("right"), (x, y))

    # name, data source, digit box, font size, digits, x, y, hide leading zeros, colour, extra images, preview text
    # Numbers are right-aligned, so x puts three-digit distances in the middle.
    numbers = [("hour", "0811", (32, 52), 48, 2, W // 2 - 80, 34, "0", GREY, "0", "10"),
               ("minute", "1011", (32, 52), 48, 2, W // 2 + 16, 34, "0", GREY, "0", "45"),
               ("metres", "2031", (68, 112), 116, 4, W // 2 - 102 - 68, 318, "1", WHITE, "-.", " 200")]
    for name, source, box, size, digits, x, y, blanking, colour, extra, sample in numbers:
        files = {f"{name}_{index}.png": glyph(char, size, box, colour) for index, char in enumerate("0123456789" + extra)}
        save_list(files, images)
        ET.SubElement(screen, "Widget", Shape="32", Name=name, X=str(x), Y=str(y),
                      Width=str(box[0] * digits), Height=str(box[1]), Value_Src=source, Digits=str(digits),
                      Alignment="0", Blanking=blanking, Spacing="0", BitmapList="|".join(files), **shared)
        for position, char in enumerate(sample):
            preview.alpha_composite(glyph(char, size, box, colour), (x + position * box[0], y))
    preview.save(HERE / f"{project}-preview.png")
    preview.convert("RGB").resize(PREVIEW, Image.LANCZOS).quantize(PREVIEW_COLOURS, dither=Image.Dither.NONE).save(
        images / "preview.png")
    ET.indent(root)
    ET.ElementTree(root).write(HERE / project / f"{project}.fprj", encoding="utf-8", xml_declaration=True)


if __name__ == "__main__":
    make("NavSimple", has_arrows=False)
    make("NavFace", has_arrows=True)
