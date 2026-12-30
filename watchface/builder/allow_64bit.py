#!/usr/bin/env python3
"""Copies the .NET compiler with its "32-bit only" flags cleared, so 64-bit Wine can run it.

Usage: allow_64bit.py COMPILE_EXE OUTPUT_EXE
"""
import struct
import sys

CLR_DIRECTORY, FLAGS_OFFSET = 14, 16
REQUIRES_32BIT, PREFERS_32BIT = 0x2, 0x20000


def clr_header(exe):
    pe = struct.unpack_from("<I", exe, 60)[0]
    sections, optional_size = struct.unpack_from("<H", exe, pe + 6)[0], struct.unpack_from("<H", exe, pe + 20)[0]
    optional = pe + 24
    address = struct.unpack_from("<I", exe, optional + 96 + CLR_DIRECTORY * 8)[0]
    for i in range(sections):
        size, start, raw_size, raw_start = struct.unpack_from("<IIII", exe, optional + optional_size + i * 40 + 8)
        if start <= address < start + max(size, raw_size):
            return raw_start + address - start
    raise SystemExit("Not a .NET program")


exe = bytearray(open(sys.argv[1], "rb").read())
at = clr_header(exe) + FLAGS_OFFSET
flags = struct.unpack_from("<I", exe, at)[0]
struct.pack_into("<I", exe, at, flags & ~(REQUIRES_32BIT | PREFERS_32BIT))
open(sys.argv[2], "wb").write(exe)
