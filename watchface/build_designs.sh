#!/bin/bash
# Draws, compiles, fixes and checks the watch faces of all designs, and puts them in the app.
# Needs the same tools as build.sh, which must have run once, and Google Chrome.
set -euo pipefail
cd "$(dirname "$0")"

WORK=.work
IMAGE=maps-to-watch-builder
OUT=../app/src/main/assets/faces
# The order gives each face its ID, so only add new designs at the end.
FACES=(cockpit glass sign dots neon rally radar daylight truck chrono contour arcade)
FIRST_ID=745600401

[ -f "$WORK/compile64.exe" ] && [ -d "$WORK/toolkit" ] || { echo "Run build.sh first"; exit 1; }
mkdir -p "$OUT" "$WORK/out" "$WORK/checks"

echo "1/4 Drawing"
python3 make_design_faces.py "$WORK/designs"

echo "2/4 Compiling"
for face in "${FACES[@]}"; do mkdir -p "$WORK/designs/$face/output"; rm -f "$WORK/out/$face.face"; done
chmod -R a+rwX "$WORK/designs" "$WORK/out"
compile() {
    docker run --rm --platform linux/amd64 --network none -v "$PWD/$WORK:/work" -w /work "$IMAGE" bash -c '
        for face in "$@"; do timeout 120 wine compile64.exe -b "Z:\\work\\designs\\$face\\$face.fprj" "Z:\\work\\out" "$face.face" 1461256429; done
    ' _ "$@"
}
jobs=()
for part in 0 3 6 9; do compile "${FACES[@]:$part:3}" > "$WORK/compile$part.log" 2>&1 & jobs+=($!); done
for job in "${jobs[@]}"; do wait "$job" || { cat "$WORK"/compile?.log; exit 1; }; done
cat "$WORK"/compile?.log > "$WORK/compile.log"
[ "$(grep -c "No Errors" "$WORK/compile.log")" -eq "${#FACES[@]}" ] || { cat "$WORK/compile.log"; exit 1; }

echo "3/4 Fixing the image format, 4/4 checking the finished files"
finish() {
    python3 "$WORK/toolkit/xiaomi_bin_fixer.py" "$WORK/out/$1.face" "$WORK/designs/$1/$1.fprj" -o "$WORK/out/$1.bin" > "$WORK/out/$1.log" \
        && python3 builder/set_id.py "$WORK/out/$1.bin" "$2" \
        && python3 check_design_faces.py "$WORK/toolkit" "$WORK/designs/$1" "$WORK/out/$1.bin" "$WORK/checks/$1.png" \
        && cp "$WORK/out/$1.bin" "$OUT/$1.bin" || { cat "$WORK/out/$1.log"; return 1; }
}
jobs=()
for i in "${!FACES[@]}"; do finish "${FACES[$i]}" $((FIRST_ID + i)) & jobs+=($!); done
for job in "${jobs[@]}"; do wait "$job"; done
cp NavNight.bin "$OUT/night.bin"
echo "Done: look at watchface/$WORK/checks before installing"
