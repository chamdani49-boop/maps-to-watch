#!/bin/bash
# Draws, compiles, fixes and checks the watch face. Result: watchface/NavNight.bin
# Needs Docker, Python 3.11+ with Pillow, git and curl.
set -euo pipefail
cd "$(dirname "$0")"

FACE=NavNight
# Its own ID, so the watch and Gadgetbridge never mix it up with an older NavNight.
FACE_ID=745600310
WORK=.work
IMAGE=maps-to-watch-builder
COMPILER_URL=https://raw.githubusercontent.com/ooflet/Mi-Create/HEAD/src/compiler/compile.exe
COMPILER_SHA=bf0f7230f4fd08ed45d9a9fd1b8359a679b04b87998825a259e0ef49ba239f30
TOOLKIT_URL=https://github.com/small2cats/xiaomi-watchface-toolkit.git
TOOLKIT_COMMIT=305ef1dee1a98cd84f2471b4b378aff318636d15

mkdir -p "$WORK/out"
if [ ! -f "$WORK/compile.exe" ]; then
    curl -fsSL "$COMPILER_URL" -o "$WORK/compile.exe.part"
    echo "$COMPILER_SHA  $WORK/compile.exe.part" | shasum -a 256 -c -
    mv "$WORK/compile.exe.part" "$WORK/compile.exe"
fi
if [ ! -d "$WORK/toolkit" ]; then
    git init -q "$WORK/toolkit.part"
    git -C "$WORK/toolkit.part" fetch -q --depth 1 "$TOOLKIT_URL" "$TOOLKIT_COMMIT"
    git -C "$WORK/toolkit.part" checkout -q --detach FETCH_HEAD
    mv "$WORK/toolkit.part" "$WORK/toolkit"
fi

echo "1/4 Drawing the face"
python3 make_night_face.py

echo "2/4 Compiling"
python3 builder/allow_64bit.py "$WORK/compile.exe" "$WORK/compile64.exe"
rm -rf "$WORK/$FACE" "$WORK/out/$FACE.face"
cp -R "$FACE" "$WORK/$FACE"
mkdir -p "$WORK/$FACE/output"
chmod -R a+rwX "$WORK/$FACE" "$WORK/out"
docker build -q --platform linux/amd64 -t "$IMAGE" builder >/dev/null
docker run --rm --platform linux/amd64 --network none -v "$PWD/$WORK:/work" -w /work "$IMAGE" \
    timeout 120 wine compile64.exe -b "Z:\\work\\$FACE\\$FACE.fprj" "Z:\\work\\out" "$FACE.face" 1461256429 \
    > "$WORK/compile.log" 2>&1 || { cat "$WORK/compile.log"; exit 1; }
grep -q "No Errors" "$WORK/compile.log" || { cat "$WORK/compile.log"; exit 1; }

echo "3/4 Fixing the image format for firmware 5.2.154"
python3 "$WORK/toolkit/xiaomi_bin_fixer.py" "$WORK/out/$FACE.face" "$WORK/$FACE/$FACE.fprj" -o "$FACE.bin"
python3 builder/set_id.py "$FACE.bin" "$FACE_ID"

echo "4/4 Rebuilding the screens from the finished file"
python3 check_night_face.py "$WORK/toolkit" "$FACE.bin" "$WORK/check.png"
echo "Done: watchface/$FACE.bin (look at watchface/$WORK/check.png before installing)"
