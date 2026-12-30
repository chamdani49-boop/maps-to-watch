#!/usr/bin/env python3
"""NavRide: a motorbike-style turn screen. White route, grey side roads, moving rider arrow, turn icon and distance.

The rider moves because its picture follows the last digit of the seconds, so it shows movement, not real position.
The watch's own animation type is avoided: it is reported to restart the 5 Lite (Mi-Create issue 82).
Uses the same weather codes as NavFace. After compiling, always run xiaomi_bin_fixer.py on the result.
"""
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw

from make_face import DEVICE_TYPE, GREY, H, HERE, PICTURES, PREVIEW, PREVIEW_COLOURS, W, WEATHER_SLOTS, WHITE, font, glyph, save_list

PROJECT, S = "NavRide", 4
MAP_W, MAP_H = W, 326
JX, JY = W // 2, 150
START = (JX, MAP_H)
YELLOW = (255, 204, 0, 255)
ROUTE_WIDTH, SIDE_WIDTH = 30, 12
ICON, ICON_XY = 88, (28, 338)
DIGIT, NUMBER_XY = (54, 88), (122, 338)
CLOCK_DIGIT, CLOCK_Y = (30, 48), 442
RIDER_W, RIDER_H, STRIP_H, FRAMES = 68, 68, 150, 10

LEFT, RIGHT, UP = (0, 128), (W, 128), (JX + 14, 0)
# picture: (route after the junction, other roads)
ROADS = {
    "straight": ([(JX, 70), UP], [LEFT, RIGHT]),
    "left": ([(70, JY - 8), (0, JY - 40)], [UP, RIGHT]),
    "right": ([(W - 70, JY - 8), (W, JY - 40)], [UP, LEFT]),
    "slight_left": ([(JX - 80, 60), (JX - 100, 0)], [(JX + 100, 0)]),
    "slight_right": ([(JX + 80, 60), (JX + 100, 0)], [(JX - 100, 0)]),
}


def up(points, scale=S):
    return [(x * scale, y * scale) for x, y in points]


def line(d, points, width, colour):
    d.line(up(points), fill=colour, width=width * S, joint="curve")
    r = width * S / 2
    for x, y in up(points):
        d.ellipse((x - r, y - r, x + r, y + r), fill=colour)


def side_road(d, end):
    """Grey road that fades out away from the junction."""
    steps = 24
    for i in reversed(range(steps)):
        shade = round(125 * (1 - i / steps) ** 0.8) + 12
        a, b = ((JX + (end[0] - JX) * t, JY + (end[1] - JY) * t) for t in (i / steps, (i + 1) / steps))
        line(d, [a, b], SIDE_WIDTH, (shade, shade, shade + 4, 255))


def road_map(name):
    im = Image.new("RGBA", (MAP_W * S, MAP_H * S), (0, 0, 0, 255))
    d = ImageDraw.Draw(im)
    if name == "idle":
        line(d, [START, (JX, 190)], ROUTE_WIDTH, (60, 60, 64, 255))
        d.text((JX * S, 110 * S), "Ready to ride", font=font(38 * S), fill=GREY, anchor="mm")
    elif name == "roundabout":
        for end in (LEFT, RIGHT, UP):
            side_road(d, end)
        r = 62
        d.ellipse([c * S for c in (JX - r - 15, JY - r - 15, JX + r + 15, JY + r + 15)], fill=(70, 70, 74, 255))
        d.ellipse([c * S for c in (JX - r + 15, JY - r + 15, JX + r - 15, JY + r - 15)], fill=(0, 0, 0, 255))
        line(d, [START, (JX, JY + r)], ROUTE_WIDTH, WHITE)
    elif name == "u_turn":
        side_road(d, UP)
        d.arc([c * S for c in (JX - 15, 75, JX + 115, 205)], 180, 360, fill=WHITE, width=ROUTE_WIDTH * S)
        line(d, [START, (JX, 140)], ROUTE_WIDTH, WHITE)
        line(d, [(JX + 100, 140), (JX + 100, 285)], ROUTE_WIDTH, WHITE)
    elif name == "arrive":
        line(d, [START, (JX, JY)], ROUTE_WIDTH, WHITE)
        d.ellipse([c * S for c in (JX - 58, 36, JX + 58, 152)], fill=YELLOW)
        d.polygon(up([(JX - 50, 122), (JX + 50, 122), (JX, 200)]), fill=YELLOW)
        d.ellipse([c * S for c in (JX - 24, 70, JX + 24, 118)], fill=(0, 0, 0, 255))
    elif name == "unknown":
        for end in (LEFT, RIGHT, UP):
            side_road(d, end)
        line(d, [START, (JX, JY)], ROUTE_WIDTH, WHITE)
    else:
        route, others = ROADS[name]
        for end in others:
            side_road(d, end)
        line(d, [START, (JX, JY), *route], ROUTE_WIDTH, WHITE)
    return im.resize((MAP_W, MAP_H), Image.LANCZOS)


def turn_icon(name):
    im = Image.new("RGBA", (ICON * S, ICON * S), (0, 0, 0, 255))
    d = ImageDraw.Draw(im)
    arrows = {
        "straight": ([(44, 80), (44, 34)], (0, -1)), "right": ([(24, 80), (24, 34), (52, 34)], (1, 0)),
        "left": ([(64, 80), (64, 34), (36, 34)], (-1, 0)),
        "slight_right": ([(30, 80), (30, 52), (52, 30)], (0.707, -0.707)),
        "slight_left": ([(58, 80), (58, 52), (36, 30)], (-0.707, -0.707)),
    }
    if name in arrows:
        points, (dx, dy) = arrows[name]
        line(d, points, 13, YELLOW)
        (x, y) = points[-1]
        d.polygon(up([(x + dx * 28, y + dy * 28), (x - dy * 24, y + dx * 24), (x + dy * 24, y - dx * 24)]), fill=YELLOW)
    elif name == "u_turn":
        d.arc([c * S for c in (15, 10, 69, 64)], 180, 360, fill=YELLOW, width=13 * S)
        line(d, [(22, 37), (22, 80)], 13, YELLOW)
        d.polygon(up([(62, 78), (40, 48), (84, 48)]), fill=YELLOW)
        d.rectangle([c * S for c in (56, 36, 69, 50)], fill=YELLOW)
    elif name == "roundabout":
        d.arc([c * S for c in (14, 14, 74, 74)], 100, 380, fill=YELLOW, width=13 * S)
        d.polygon(up([(66, 78), (44, 50), (86, 50)]), fill=YELLOW)
    elif name == "arrive":
        line(d, [(24, 10), (24, 80)], 8, YELLOW)
        d.polygon(up([(24, 8), (78, 28), (24, 50)]), fill=YELLOW)
    elif name == "unknown":
        d.text((44 * S, 44 * S), "?", font=font(84 * S), fill=YELLOW, anchor="mm")
    else:
        d.ellipse([c * S for c in (34, 34, 54, 54)], fill=GREY)
    return im.resize((ICON, ICON), Image.LANCZOS)


def rider():
    im = Image.new("RGBA", (RIDER_W * S, RIDER_H * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.polygon(up([(34, 0), (68, 66), (34, 53), (0, 66)]), fill=(0, 0, 0, 255))
    d.polygon(up([(34, 12), (58, 57), (34, 46), (10, 57)]), fill=YELLOW)
    return im.resize((RIDER_W, RIDER_H), Image.LANCZOS)


def rider_frame(index):
    strip = Image.new("RGBA", (RIDER_W, STRIP_H), (0, 0, 0, 0))
    strip.alpha_composite(rider(), (0, round((STRIP_H - RIDER_H) * (1 - index / (FRAMES - 1)))))
    return strip


RIDER_XY = (JX - RIDER_W // 2, MAP_H - STRIP_H)


def save_rider(images):
    """Like save_list, but keeps transparency so the road shows around the rider."""
    sheet = Image.new("RGBA", (RIDER_W * FRAMES, STRIP_H))
    for i in range(FRAMES):
        sheet.paste(rider_frame(i), (i * RIDER_W, 0))
    sheet = sheet.quantize(64, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).convert("RGBA")
    names = [f"rider_{i}.png" for i in range(FRAMES)]
    for i, name in enumerate(names):
        sheet.crop((i * RIDER_W, 0, (i + 1) * RIDER_W, STRIP_H)).save(images / name)
    return names


def background():
    im = Image.new("RGBA", (W, H), (0, 0, 0, 255))
    d = ImageDraw.Draw(im)
    d.text((NUMBER_XY[0] + 4 * DIGIT[0] + 6, NUMBER_XY[1] + 78), "m", font=font(40), fill=WHITE, anchor="ls")
    d.text((W / 2, CLOCK_Y + 22), ":", font=font(40), fill=GREY, anchor="mm")
    return im


def compose(name, metres, second):
    screen = background()
    screen.alpha_composite(road_map(name), (0, 0))
    screen.alpha_composite(rider_frame(second), RIDER_XY)
    screen.alpha_composite(turn_icon(name), ICON_XY)
    for i, char in enumerate(str(metres).rjust(4)):
        if char != " ":
            screen.alpha_composite(glyph(char, 92, DIGIT, WHITE), (NUMBER_XY[0] + i * DIGIT[0], NUMBER_XY[1]))
    for x, char in zip((W // 2 - 75, W // 2 - 45, W // 2 + 15, W // 2 + 45), "1045"):
        screen.alpha_composite(glyph(char, 40, CLOCK_DIGIT, GREY), (x, CLOCK_Y))
    return screen


def on_watch(im):
    """Preview only: show the watch's rounded corners."""
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, W - 1, H - 1), radius=110, fill=255)
    framed = Image.new("RGB", (W + 30, H + 30), (45, 45, 50))
    framed.paste(im.convert("RGB"), (15, 15), mask)
    return framed


def main():
    images = HERE / PROJECT / "images"
    images.mkdir(parents=True, exist_ok=True)
    save_list({"background.png": background()}, images)
    names = [PICTURES.get(slot, "idle") for slot in range(WEATHER_SLOTS)]
    save_list({f"map_{n}.png": road_map(n) for n in sorted(set(names))}, images)
    save_list({f"icon_{n}.png": turn_icon(n) for n in sorted(set(names))}, images)

    root = ET.Element("FaceProject", DeviceType=DEVICE_TYPE, Id="")
    screen = ET.SubElement(root, "Screen", Title=PROJECT, Bitmap="preview.png")
    shared = {"Alpha": "255", "Visible_Src": "0"}
    ET.SubElement(screen, "Widget", Shape="30", Name="background", Bitmap="background.png",
                  X="0", Y="0", Width=str(W), Height=str(H), **shared)
    for name, source, files, (x, y), w, h in (
        ("map", "3031", [f"map_{n}.png" for n in names], (0, 0), MAP_W, MAP_H),
        ("rider", "1911", save_rider(images), RIDER_XY, RIDER_W, STRIP_H),
        ("icon", "3031", [f"icon_{n}.png" for n in names], ICON_XY, ICON, ICON),
    ):
        ET.SubElement(screen, "Widget", Shape="31", Name=name, X=str(x), Y=str(y), Width=str(w), Height=str(h),
                      Index_Src=source, DefaultIndex="0", Alignment="0", Spacing="0", Blanking="0",
                      BitmapList="|".join(f"({i}):{f}" for i, f in enumerate(files)), **shared)
    for name, source, box, size, digits, (x, y), blanking, colour, extra in (
        ("hour", "0811", CLOCK_DIGIT, 40, 2, (W // 2 - 75, CLOCK_Y), "0", GREY, "0"),
        ("minute", "1011", CLOCK_DIGIT, 40, 2, (W // 2 + 15, CLOCK_Y), "0", GREY, "0"),
        ("metres", "2031", DIGIT, 92, 4, NUMBER_XY, "1", WHITE, "-."),
    ):
        files = {f"{name}_{i}.png": glyph(c, size, box, colour) for i, c in enumerate("0123456789" + extra)}
        save_list(files, images)
        ET.SubElement(screen, "Widget", Shape="32", Name=name, X=str(x), Y=str(y), Width=str(box[0] * digits),
                      Height=str(box[1]), Value_Src=source, Digits=str(digits), Alignment="0", Blanking=blanking,
                      Spacing="0", BitmapList="|".join(files), **shared)
    compose("right", 300, 4).convert("RGB").resize(PREVIEW, Image.LANCZOS).quantize(
        PREVIEW_COLOURS, dither=Image.Dither.NONE).save(images / "preview.png")
    ET.indent(root)
    ET.ElementTree(root).write(HERE / PROJECT / f"{PROJECT}.fprj", encoding="utf-8", xml_declaration=True)

    order = ["right", "left", "straight", "slight_left", "slight_right", "u_turn", "roundabout", "arrive", "unknown", "idle"]
    cell = (W + 30, H + 30)
    sheet = Image.new("RGB", (cell[0] * 5, cell[1] * 2))
    for i, name in enumerate(order):
        metres = {"straight": 1200, "arrive": 50, "idle": 0}.get(name, 300)
        sheet.paste(on_watch(compose(name, metres, 2)), (i % 5 * cell[0], i // 5 * cell[1]))
    sheet.resize((cell[0] * 5 * 3 // 5, cell[1] * 2 * 3 // 5), Image.LANCZOS).save(HERE / "NavRide-sheet.png")
    frames = [on_watch(compose(n, 300 - 30 * s, s)) for n in ("right", "slight_left", "u_turn") for s in range(FRAMES)]
    frames[0].save(HERE / "NavRide-preview.gif", save_all=True, append_images=frames[1:], duration=1000, loop=0)


if __name__ == "__main__":
    main()
