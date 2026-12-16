#!/usr/bin/env python3
"""Exit 0 when the second PNG is not the simulator home screen.

Mean absolute RGB difference against a home-screen reference. A status-bar
clock change stays well under the threshold. A full app UI does not.
"""

import struct
import sys
import zlib


def decode_png(path):
    data = open(path, "rb").read()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise SystemExit(f"not a png: {path}")
    index = 8
    width = height = color = None
    idat = b""
    while index < len(data):
        length = struct.unpack(">I", data[index:index + 4])[0]
        kind = data[index + 4:index + 8]
        chunk = data[index + 8:index + 8 + length]
        if kind == b"IHDR":
            width, height, _bit, color, _comp, _filt, _inter = struct.unpack(">IIBBBBB", chunk)
        elif kind == b"IDAT":
            idat += chunk
        index += 12 + length
    if color not in (2, 6):
        raise SystemExit(f"unsupported png color type {color} in {path}")
    channels = 3 if color == 2 else 4
    raw = zlib.decompress(idat)
    stride = width * channels
    rows = []
    previous = bytearray(stride)
    cursor = 0

    def paeth(left, up, upper_left):
        estimate = left + up - upper_left
        if abs(estimate - left) <= abs(estimate - up) and abs(estimate - left) <= abs(estimate - upper_left):
            return left
        if abs(estimate - up) <= abs(estimate - upper_left):
            return up
        return upper_left

    for _y in range(height):
        filter_type = raw[cursor]
        cursor += 1
        row = bytearray(raw[cursor:cursor + stride])
        cursor += stride
        if filter_type == 1:
            for x in range(stride):
                left = row[x - channels] if x >= channels else 0
                row[x] = (row[x] + left) & 255
        elif filter_type == 2:
            for x in range(stride):
                row[x] = (row[x] + previous[x]) & 255
        elif filter_type == 3:
            for x in range(stride):
                left = row[x - channels] if x >= channels else 0
                row[x] = (row[x] + ((left + previous[x]) // 2)) & 255
        elif filter_type == 4:
            for x in range(stride):
                left = row[x - channels] if x >= channels else 0
                upper_left = previous[x - channels] if x >= channels else 0
                row[x] = (row[x] + paeth(left, previous[x], upper_left)) & 255
        elif filter_type != 0:
            raise SystemExit(f"unsupported png filter {filter_type} in {path}")
        rows.append(row)
        previous = row
    return width, height, channels, rows


def mean_abs(home, shot):
    hw, hh, hc, hrows = home
    sw, sh, sc, srows = shot
    if (hw, hh) != (sw, sh):
        return None
    total = 0
    count = 0
    step = 4
    for y in range(0, hh, step):
        left = hrows[y]
        right = srows[y]
        for x in range(0, hw, step):
            ho = x * hc
            so = x * sc
            total += abs(left[ho] - right[so]) + abs(left[ho + 1] - right[so + 1]) + abs(left[ho + 2] - right[so + 2])
            count += 3
    return total / max(count, 1)


def main():
    if len(sys.argv) != 3:
        raise SystemExit("usage: ios-shot-is-home.py home.png shot.png")
    home = decode_png(sys.argv[1])
    shot = decode_png(sys.argv[2])
    print(f"size {home[0]}x{home[1]} {shot[0]}x{shot[1]}")
    delta = mean_abs(home, shot)
    if delta is None:
        print("screenshot size differs from the home reference")
        raise SystemExit(3)
    print(f"home-screen mean abs diff {delta:.2f}")
    # Identical frames and a ticking status bar stay under this. An app UI does not.
    if delta < 12.0:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
