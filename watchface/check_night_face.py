#!/usr/bin/env python3
"""Rebuilds the NavNight screens from the pictures inside a finished face file, and lists what takes up space.

Usage: check_night_face.py TOOLKIT_FOLDER FACE_FILE SHEET_PNG
"""
import pathlib
import struct
import sys

from PIL import Image

import make_night_face as face

sys.path.insert(0, sys.argv[1])
import xiaomi_bin_fixer as fixer

path = pathlib.Path(sys.argv[2])
fixer.verify_bin(path)
raw = path.read_bytes()


def picture(block):
    if block[12:16] == b"\x43\x08\x20\x00":
        w, h, rows = fixer.decode_4308_block(block)
        colours = struct.unpack_from(">H", block, 20)[0]
        palette = [(r, g, b, a) for b, g, r, a in struct.iter_unpack("4B", block[24:24 + 4 * colours])]
        out = Image.new("RGBA", (w, h))
        out.putdata([palette[i] for i in fixer._unfilter_png_rows(rows, w, h, 1)])
        return out
    w, h, pixels = fixer.decode_4c18_block(block)
    out = Image.new("RGBA", (w, h))
    values = []
    for i in range(0, len(pixels), 3):
        colour = pixels[i] | pixels[i + 1] << 8
        values.append(((colour >> 11) * 255 // 31, (colour >> 5 & 63) * 255 // 63, (colour & 31) * 255 // 31, pixels[i + 2]))
    out.putdata(values)
    return out


single, lists = [], []
for record in fixer._parse_bin_descriptors(raw).records:
    at = record.doff
    if record.section_idx == 2:
        print("background", record.dsz)
        single.append(picture(raw[at + 12:at + record.dsz]))
    elif record.section_idx == 3:
        count = raw[at + 1]
        sizes = struct.unpack_from(f"<{count}I", raw, at + 12)
        print("list of", count, "size", record.dsz, "smallest", min(sizes), "largest", max(sizes))
        start, items = at + 12 + 4 * count, []
        for size in sizes:
            items.append(raw[start:start + size])
            start += size
        lists.append(items)
print("total", len(raw))
turns, lights, boxes, hours, minutes, digits = lists
order = [(10, 300), (11, 50), (12, 1200), (16, 300), (17, 300), (6, 300), (13, 300), (19, 50), (20, 300), (0, 0)]
sheet = Image.new("RGB", (440 * 5, 532 * 2))
for n, (slot, metres) in enumerate(order):
    screen = single[0].copy()
    screen.alpha_composite(picture(turns[slot]), (0, face.SCENE_Y))
    screen.alpha_composite(picture(lights[n]), face.LIGHT_XY)
    screen.alpha_composite(picture(boxes[slot]), face.BOX_XY)
    text = str(metres)
    x = face.NUMBER_XY[0] + (4 - len(text)) * face.DIGIT[0] // 2
    for i, char in enumerate(text):
        screen.alpha_composite(picture(digits[int(char)]), (x + i * face.DIGIT[0], face.NUMBER_XY[1]))
    sheet.paste(face.on_watch(screen), (n % 5 * 440, n // 5 * 532))
sheet.resize((1320, 638), Image.LANCZOS).save(sys.argv[3])
