"""Reads the pictures back out of a finished watch face file."""
import struct
import sys
from pathlib import Path

from PIL import Image


def picture(fixer, block):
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


def read_face(toolkit, path):
    """The background and every picture list, in the order of the project. Stops if the file is damaged."""
    if toolkit not in sys.path:
        sys.path.insert(0, toolkit)
    import xiaomi_bin_fixer as fixer
    fixer.verify_bin(Path(path))
    raw = Path(path).read_bytes()
    background, lists = None, []
    for record in fixer._parse_bin_descriptors(raw).records:
        at = record.doff
        if record.section_idx == 2:
            background = picture(fixer, raw[at + 12:at + record.dsz])
        elif record.section_idx == 3:
            count = raw[at + 1]
            sizes = struct.unpack_from(f"<{count}I", raw, at + 12)
            start, items = at + 12 + 4 * count, []
            for size in sizes:
                items.append(picture(fixer, raw[start:start + size]))
                start += size
            lists.append(items)
    return background, lists
