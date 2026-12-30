"""Writes the face's ID into a finished file, because the compiler ignores the ID in the project.

The watch and Gadgetbridge use the ID to tell faces apart. Usage: set_id.py FACE.bin ID
"""
import sys
from pathlib import Path

ID_FIELD = slice(0x28, 0x68)


def main():
    path, face_id = Path(sys.argv[1]), sys.argv[2]
    if not (face_id.isascii() and face_id.isdigit()):
        sys.exit(f"Not a face ID: {face_id}")
    data = bytearray(path.read_bytes())
    if not bytes(data[ID_FIELD]).rstrip(b"\0").isdigit():
        sys.exit("No ID found where it should be. Has the file format changed?")
    data[ID_FIELD] = face_id.encode().ljust(ID_FIELD.stop - ID_FIELD.start, b"\0")
    path.write_bytes(data)


if __name__ == "__main__":
    main()
