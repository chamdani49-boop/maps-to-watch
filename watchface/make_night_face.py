#!/usr/bin/env python3
"""NavNight: a night road with a glowing lane that bends to show the turn, a turn box and a big distance.

To keep the file small, the road and the arrow are stored once, in the background. Each turn only replaces the strip
between the distance and the arrow tip, and slots without a turn are transparent.
The lane bends only for a turn that is close. Until then it stays straight, and the box shows the turn to come.
The moving light follows the last digit of the seconds. The watch's own animation type is avoided because it is
reported to restart the 5 Lite (Mi-Create issue 82). The watch drops the first digit of a
four-digit number, so longer distances arrive as tenths of a kilometre and a picture adds the point and "km".
After compiling, always run xiaomi_bin_fixer.py on the result.
"""
import xml.etree.ElementTree as ET

from PIL import Image, ImageChops, ImageDraw, ImageFilter

from make_face import DEVICE_TYPE, GREY, H, HERE, PICTURES, PREVIEW, PREVIEW_COLOURS, W, WEATHER_SLOTS, WHITE, font, glyph, save_list
from make_ride_face import on_watch, turn_icon

PROJECT, S = "NavNight", 3
FACE_TITLE = "NavNight km"
CX = W // 2
# The road is drawn in its own coordinates, starting SCENE_Y pixels down the screen. The horizon is above it.
SCENE_Y, SCENE_H, HORIZON = 164, 338, -110
FRONT = 272
STRIP_H, TIP = 120, 122
ROAD_HALF, LANE_HALF = 235, 62
VIOLET, ORANGE = (108, 98, 255), (255, 140, 50)
BOX, BOX_XY = 100, (38, 40)
DIGIT, NUMBER_XY, LABEL_Y = (54, 88), (152, 34), 140
CLOCK_DIGIT, CLOCK_Y = (30, 48), 440
FRAMES, SCENE_COLOURS = 10, 240
LIGHT_XY, LIGHT_W, LIGHT_H = (CX - 66, SCENE_Y + 94), 132, 178
ARROW_TIP, ARROW_LEFT, ARROW_RIGHT = (CX, TIP), (CX - 64, TIP + 100), (CX + 64, TIP + 100)
ARROW_NOTCH, ARROW_RIDGE = (CX, TIP + 78), (CX, TIP + 48)
CLEAR = (0, 0, 0, 0)
DIGIT_SIZE = 86
UNIT_XY, UNIT_W, UNIT_H = (152, 34), 216, 122
# Xiaomi weather number -> (road picture, turn box, unit picture). Keep in step with Direction.java.
SLOTS = {slot: (name, name, "metres") for slot, name in PICTURES.items()} | {
    7: ("straight", "left", "metres"), 8: ("straight", "right", "metres"),
    14: ("straight", "slight_left", "metres"), 15: ("straight", "slight_right", "metres"),
    1: ("straight", "straight", "km"), 2: ("straight", "left", "km"), 3: ("straight", "right", "km"),
    4: ("straight", "slight_left", "km"), 5: ("straight", "slight_right", "km"), 9: ("straight", "u_turn", "km"),
    18: ("straight", "roundabout", "km"), 29: ("straight", "unknown", "km"), 30: ("straight", "straight", "none"),
}
IDLE_SLOT = ("idle", "idle", "metres")


def scale(points):
    return [(x * S, y * S) for x, y in points]


def half(y, front):
    """Half width at height y of something that is `front` pixels wide on each side at the front edge."""
    return front * (y - HORIZON) / (FRONT - HORIZON)


def path(front, top, bottom, inner=None):
    if inner is None:
        return [(CX - half(top, front), top), (CX + half(top, front), top), (CX + half(bottom, front), bottom), (CX - half(bottom, front), bottom)]
    return [(CX + half(top, inner), top), (CX + half(top, front), top), (CX + half(bottom, front), bottom), (CX + half(bottom, inner), bottom)]


def mask_of(*shapes):
    mask = Image.new("L", (W * S, SCENE_H * S), 0)
    d = ImageDraw.Draw(mask)
    for shape in shapes:
        d.polygon(scale(shape), fill=255)
    return mask


def fade(stops):
    """Brightness by height, from (y, brightness) points."""
    column = Image.new("L", (1, SCENE_H * S))
    values = []
    for row in range(SCENE_H * S):
        y = row / S
        value = stops[0][1] if y <= stops[0][0] else stops[-1][1]
        for (y0, v0), (y1, v1) in zip(stops, stops[1:]):
            if y0 <= y <= y1:
                value = v0 + (v1 - v0) * (y - y0) / (y1 - y0)
        values.append(round(value))
    column.putdata(values)
    return column.resize((W * S, SCENE_H * S))


def lit(im, mask, colour, *stops):
    im.paste(colour, (0, 0), ImageChops.multiply(mask, fade(stops)))


def turn_shapes(name):
    """The part of the route after the straight approach."""
    if name in ("left", "right"):
        side = 1 if name == "right" else -1
        return [path(LANE_HALF, 38, STRIP_H), [(CX - side * half(38, LANE_HALF), 38), (CX + side * W, 38), (CX + side * W, 74), (CX - side * half(74, LANE_HALF), 74)]]
    if name in ("slight_left", "slight_right"):
        side = 1 if name == "slight_right" else -1
        w = half(94, LANE_HALF)
        return [path(LANE_HALF, 94, STRIP_H), [(CX - w, 94), (CX + w, 94), (CX + side * 132 + 20, 4), (CX + side * 132 - 20, 4)]]
    if name == "u_turn":
        return [path(LANE_HALF, 16, STRIP_H), [(CX - half(16, LANE_HALF), 16), (CX + 128, 16), (CX + 128, 46), (CX, 46)],
                [(CX + 92, 16), (CX + 128, 16), (CX + 132, 68), (CX + 94, 68)], [(CX + 72, 64), (CX + 154, 64), (CX + 115, 100)]]
    return [path(LANE_HALF, 74, STRIP_H)]


def rider(im):
    d = ImageDraw.Draw(im)
    d.polygon(scale([ARROW_TIP, ARROW_LEFT, ARROW_RIDGE]), fill=(255, 255, 255))
    d.polygon(scale([ARROW_TIP, ARROW_RIGHT, ARROW_RIDGE]), fill=(214, 212, 252))
    d.polygon(scale([ARROW_LEFT, ARROW_RIDGE, ARROW_RIGHT, ARROW_NOTCH]), fill=(150, 146, 246))


def scene(name):
    im = Image.new("RGB", (W * S, SCENE_H * S), (0, 0, 0))
    lit(im, mask_of(path(ROAD_HALF, 0, SCENE_H)), (36, 36, 46), (0, 20), (200, 255), (SCENE_H, 0))
    glow = Image.new("L", im.size, 0)
    ImageDraw.Draw(glow).ellipse([c * S for c in (CX - 104, 108, CX + 104, 264)], fill=95)
    im.paste(VIOLET, (0, 0), glow.filter(ImageFilter.GaussianBlur(5 * S)))
    edge = path(ROAD_HALF + 12, 0, SCENE_H, ROAD_HALF)
    lit(im, mask_of(edge, [(2 * CX - x, y) for x, y in edge]), VIOLET, (0, 15), (190, 150), (SCENE_H, 0))
    turning = name not in ("straight", "idle")
    if name in ("left", "right", "unknown"):
        lit(im, mask_of([(0, 32), (W, 32), (W, 80), (0, 80)]), (48, 48, 62), (0, 255), (SCENE_H, 255))
    if name == "roundabout":
        ring = Image.new("L", im.size, 0)
        d = ImageDraw.Draw(ring)
        d.ellipse([c * S for c in (CX - 94, 8, CX + 94, 82)], fill=255)
        d.ellipse([c * S for c in (CX - 50, 28, CX + 50, 58)], fill=0)
        im.paste(VIOLET, (0, 0), ring)
    if turning:
        shapes = mask_of(*turn_shapes(name))
        im.paste(VIOLET, (0, 0), shapes.filter(ImageFilter.GaussianBlur(6 * S)).point(lambda v: v * 0.35))
        im.paste(VIOLET, (0, 0), shapes)
    else:
        lit(im, mask_of(path(LANE_HALF, 0, STRIP_H)), VIOLET, (0, 0), (STRIP_H, 255))
    lit(im, mask_of(path(LANE_HALF, STRIP_H, SCENE_H)), VIOLET, (STRIP_H, 255), (190, 230), (FRONT, 0))
    if name == "arrive":
        d = ImageDraw.Draw(im)
        d.ellipse([c * S for c in (CX - 32, 2, CX + 32, 66)], fill=ORANGE)
        d.polygon(scale([(CX - 29, 47), (CX + 29, 47), (CX, 90)]), fill=ORANGE)
        d.ellipse([c * S for c in (CX - 12, 22, CX + 12, 46)], fill=(255, 255, 255))
    rider(im)
    return im.resize((W, SCENE_H), Image.LANCZOS)


def box(name):
    """Black turn box with a white outline."""
    im = Image.new("RGBA", (BOX * S, BOX * S), (0, 0, 0, 255))
    outline = (90, 90, 100, 255) if name == "idle" else WHITE
    ImageDraw.Draw(im).rounded_rectangle((S, S, BOX * S - 1 - S, BOX * S - 1 - S), radius=30 * S, outline=outline, width=4 * S)
    im = im.resize((BOX, BOX), Image.LANCZOS)
    if name != "idle":
        icon = turn_icon(name).convert("RGB").getchannel("R").resize((74, 74), Image.LANCZOS)
        im.paste((*(ORANGE if name == "arrive" else (136, 126, 255)), 255), (13, 13), icon)
    return im


def draw_all():
    """Every scene with one shared set of colours, so a strip matches the background around it."""
    names = ["idle", *sorted(set(PICTURES.values()))]
    sheet = Image.new("RGB", (W * (len(names) + 1), H))
    # Large blocks of the small details' colours, so they keep their own place among the shared colours.
    for i, colour in enumerate((ORANGE, GREY[:3], (90, 90, 100), (255, 255, 255))):
        sheet.paste(colour, (W * len(names) + i * 100, 0, W * len(names) + (i + 1) * 100, H))
    for i, name in enumerate(names):
        sheet.paste(scene(name), (i * W, SCENE_Y))
    d = ImageDraw.Draw(sheet)
    sheet.paste(box("idle"), BOX_XY)
    d.text((CX, CLOCK_Y + 20), ":", font=font(38), fill=GREY, anchor="mm")
    sheet = sheet.quantize(SCENE_COLOURS, dither=Image.Dither.NONE).convert("RGBA")
    screens = {name: sheet.crop((i * W, 0, (i + 1) * W, H)) for i, name in enumerate(names)}
    strips = {name: im.crop((0, SCENE_Y, W, SCENE_Y + STRIP_H)) for name, im in screens.items()}
    strips["idle"] = strips["straight"] = Image.new("RGBA", (W, STRIP_H), CLEAR)
    return screens["idle"], strips


def light(index):
    """A soft light that slides up the lane and passes under the arrow."""
    centre = 265 - index * 17
    lane = mask_of(path(LANE_HALF - 6, 95, FRONT))
    lane = ImageChops.multiply(lane, fade([(0, 0), (centre - 26, 0), (centre, 190), (centre + 26, 0), (SCENE_H, 0)]))
    lane = ImageChops.multiply(lane, fade([(195, 255), (FRONT - 8, 0)]))
    d = ImageDraw.Draw(lane)
    d.polygon(scale([ARROW_TIP, ARROW_LEFT, ARROW_NOTCH, ARROW_RIGHT]), fill=0)
    im = Image.new("RGBA", lane.size, (225, 222, 255, 0))
    im.putalpha(lane)
    x, y = LIGHT_XY[0], LIGHT_XY[1] - SCENE_Y
    im = im.resize((W, SCENE_H), Image.LANCZOS).crop((x, y, x + LIGHT_W, y + LIGHT_H))
    return im.quantize(32, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).convert("RGBA")


def unit(name):
    """Drawn over the number: "metres", a point and "km" for tenths of a kilometre, or "GO" without a number."""
    im = Image.new("RGBA", (UNIT_W * S, UNIT_H * S), CLEAR)
    d = ImageDraw.Draw(im)
    middle = UNIT_W * S // 2
    if name == "metres":
        d.text((middle, (LABEL_Y - UNIT_XY[1]) * S), "metres", font=font(26 * S), fill=GREY, anchor="mm")
        return im.resize((UNIT_W, UNIT_H), Image.LANCZOS)
    top = 0 if name == "none" else 92
    d.rectangle((0, top * S, UNIT_W * S, UNIT_H * S), fill=(0, 0, 0, 255))
    d.text((middle, (LABEL_Y - UNIT_XY[1]) * S), "km" if name == "km" else "follow the road", font=font(26 * S), fill=GREY, anchor="mm")
    if name == "km":
        d.ellipse([c * S for c in (UNIT_W / 2 - 8, 60, UNIT_W / 2 + 8, 76)], fill=(0, 0, 0, 255))
        d.ellipse([c * S for c in (UNIT_W / 2 - 5.5, 63, UNIT_W / 2 + 5.5, 74)], fill=WHITE)
    else:
        d.text((middle, 44 * S), "GO", font=font(80 * S), fill=WHITE, anchor="mm")
    return im.resize((UNIT_W, UNIT_H), Image.LANCZOS)


def compose(background, strips, boxes, lights, units, slot, metres, second):
    road, turn, unit_name = SLOTS.get(slot, IDLE_SLOT)
    screen = background.copy()
    screen.alpha_composite(strips[road], (0, SCENE_Y))
    screen.alpha_composite(lights[second], LIGHT_XY)
    screen.alpha_composite(boxes[turn], BOX_XY)
    text = str(metres)
    start = NUMBER_XY[0] + (4 - len(text)) * DIGIT[0] // 2
    for i, char in enumerate(text):
        screen.alpha_composite(glyph(char, DIGIT_SIZE, DIGIT, WHITE), (start + i * DIGIT[0], NUMBER_XY[1]))
    screen.alpha_composite(units[unit_name], UNIT_XY)
    for x, char in zip((CX - 75, CX - 45, CX + 15, CX + 45), "1045"):
        screen.alpha_composite(glyph(char, 38, CLOCK_DIGIT, GREY), (x, CLOCK_Y))
    return screen


# slot, number sent by the app
EXAMPLES = [(3, 19), (8, 900), (10, 200), (11, 50), (30, 0), (14, 600), (16, 250), (6, 100), (13, 150), (19, 20)]


def save_previews(parts):
    cell = (W + 30, H + 30)
    sheet = Image.new("RGB", (cell[0] * 5, cell[1] * 2))
    for i, (slot, number) in enumerate(EXAMPLES):
        sheet.paste(on_watch(compose(*parts, slot, number, 8)), (i % 5 * cell[0], i // 5 * cell[1]))
    sheet.resize((cell[0] * 3, cell[1] * 6 // 5), Image.LANCZOS).save(HERE / f"{PROJECT}-sheet.png")
    ride = [(3, 12)] * 3 + [(3, 10)] * 2 + [(8, 900 - 100 * i) for i in range(6)] + [(10, 300 - 30 * i) for i in range(9)]
    frames = [on_watch(compose(*parts, slot, number, i % FRAMES)) for i, (slot, number) in enumerate(ride)]
    frames[0].save(HERE / f"{PROJECT}-preview.gif", save_all=True, append_images=frames[1:], duration=1000, loop=0)


def main():
    images = HERE / PROJECT / "images"
    images.mkdir(parents=True, exist_ok=True)
    for old in images.glob("*.png"):
        old.unlink()
    background, strips = draw_all()
    background.save(images / "background.png")
    boxes = {name: box(name) for name in strips if name != "idle"}
    save_list({f"box_{name}.png": im for name, im in boxes.items()}, images)
    boxes["idle"] = Image.new("RGBA", (BOX, BOX), CLEAR)
    boxes["idle"].save(images / "box_idle.png")
    for name, im in strips.items():
        im.save(images / f"turn_{name}.png")
    lights = [light(i) for i in range(FRAMES)]
    for i, im in enumerate(lights):
        im.save(images / f"light_{i}.png")

    units = {name: unit(name) for name in ("metres", "km", "none")}
    for name, im in units.items():
        im.quantize(32, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).convert("RGBA").save(images / f"unit_{name}.png")
    slots = [SLOTS.get(slot, IDLE_SLOT) for slot in range(WEATHER_SLOTS)]
    root = ET.Element("FaceProject", DeviceType=DEVICE_TYPE, Id="")
    screen = ET.SubElement(root, "Screen", Title=FACE_TITLE, Bitmap="preview.png")
    shared = {"Alpha": "255", "Visible_Src": "0"}
    ET.SubElement(screen, "Widget", Shape="30", Name="background", Bitmap="background.png",
                  X="0", Y="0", Width=str(W), Height=str(H), **shared)
    for name, source, files, (x, y), w, h in (
        ("turn", "3031", [f"turn_{road}.png" for road, _, _ in slots], (0, SCENE_Y), W, STRIP_H),
        ("light", "1911", [f"light_{i}.png" for i in range(FRAMES)], LIGHT_XY, LIGHT_W, LIGHT_H),
        ("box", "3031", [f"box_{turn}.png" for _, turn, _ in slots], BOX_XY, BOX, BOX),
    ):
        ET.SubElement(screen, "Widget", Shape="31", Name=name, X=str(x), Y=str(y), Width=str(w), Height=str(h),
                      Index_Src=source, DefaultIndex="0", Alignment="0", Spacing="0", Blanking="0",
                      BitmapList="|".join(f"({i}):{f}" for i, f in enumerate(files)), **shared)
    for name, source, size_box, size, digits, (x, y), align, blanking, colour, extra in (
        ("hour", "0811", CLOCK_DIGIT, 38, 2, (CX - 75, CLOCK_Y), "0", "0", GREY, "0"),
        ("minute", "1011", CLOCK_DIGIT, 38, 2, (CX + 15, CLOCK_Y), "0", "0", GREY, "0"),
        ("metres", "2031", DIGIT, DIGIT_SIZE, 4, NUMBER_XY, "1", "1", WHITE, "-."),
    ):
        files = {f"{name}_{i}.png": glyph(c, size, size_box, colour) for i, c in enumerate("0123456789" + extra)}
        save_list(files, images)
        ET.SubElement(screen, "Widget", Shape="32", Name=name, X=str(x), Y=str(y), Width=str(size_box[0] * digits),
                      Height=str(size_box[1]), Value_Src=source, Digits=str(digits), Alignment=align, Blanking=blanking,
                      Spacing="0", BitmapList="|".join(files), **shared)
    ET.SubElement(screen, "Widget", Shape="31", Name="unit", X=str(UNIT_XY[0]), Y=str(UNIT_XY[1]), Width=str(UNIT_W),
                  Height=str(UNIT_H), Index_Src="3031", DefaultIndex="0", Alignment="0", Spacing="0", Blanking="0",
                  BitmapList="|".join(f"({i}):unit_{name}.png" for i, (_, _, name) in enumerate(slots)), **shared)
    parts = (background, strips, boxes, lights, units)
    compose(*parts, 3, 19, 8).convert("RGB").resize(PREVIEW, Image.LANCZOS).quantize(
        PREVIEW_COLOURS, dither=Image.Dither.NONE).save(images / "preview.png")
    ET.indent(root)
    ET.ElementTree(root).write(HERE / PROJECT / f"{PROJECT}.fprj", encoding="utf-8", xml_declaration=True)
    save_previews(parts)


if __name__ == "__main__":
    main()
