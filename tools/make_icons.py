"""Generate Nova AI legacy launcher PNGs without third-party libraries."""
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def inside_polygon(x, y, points):
    inside = False
    j = len(points) - 1
    for i in range(len(points)):
        xi, yi = points[i]
        xj, yj = points[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
            inside = not inside
        j = i
    return inside


def rounded_rect(x, y, left, top, right, bottom, radius):
    if x < left or x > right or y < top or y > bottom:
        return False
    cx = min(max(x, left + radius), right - radius)
    cy = min(max(y, top + radius), bottom - radius)
    return (x - cx) ** 2 + (y - cy) ** 2 <= radius ** 2


def pixel(u, v):
    dx = u - 0.5
    dy = v - 0.44
    glow = math.exp(-((dx * dx + dy * dy) / 0.075))
    r = int(8 + 14 * glow + 5 * (1 - v))
    g = int(10 + 12 * glow + 8 * (1 - v))
    b = int(18 + 30 * glow + 9 * (1 - v))

    bubble = rounded_rect(u, v, 0.20, 0.20, 0.80, 0.71, 0.15)
    tail = inside_polygon(u, v, [(0.28, 0.64), (0.36, 0.84), (0.47, 0.66)])
    if bubble or tail:
        r, g, b = 247, 248, 252

    points = []
    for i in range(16):
        angle = -math.pi / 2 + i * math.pi / 8
        radius = 0.225 if i % 2 == 0 else 0.088
        points.append((0.5 + math.cos(angle) * radius, 0.46 + math.sin(angle) * radius))
    if inside_polygon(u, v, points):
        r, g, b = 11, 13, 22

    if (u - 0.725) ** 2 + (v - 0.315) ** 2 <= 0.046 ** 2:
        r, g, b = 34, 211, 166

    return r, g, b


def render(size):
    scale = 3
    big = size * scale
    samples = [[None] * size for _ in range(size)]
    for y in range(size):
        for x in range(size):
            total_r = total_g = total_b = 0
            for sy in range(scale):
                for sx in range(scale):
                    u = (x * scale + sx + 0.5) / big
                    v = (y * scale + sy + 0.5) / big
                    r, g, b = pixel(u, v)
                    total_r += r
                    total_g += g
                    total_b += b
            count = scale * scale
            samples[y][x] = (total_r // count, total_g // count, total_b // count)

    raw = bytearray()
    for row in samples:
        raw.append(0)
        for r, g, b in row:
            raw.extend((r, g, b, 255))

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + chunk(b"IEND", b"")
    )


density_sizes = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}

for density, size in density_sizes.items():
    folder = os.path.join(ROOT, "app", "src", "main", "res", "mipmap-" + density)
    os.makedirs(folder, exist_ok=True)
    data = render(size)
    for name in ("ic_launcher.png", "ic_launcher_round.png"):
        with open(os.path.join(folder, name), "wb") as handle:
            handle.write(data)

assets = os.path.join(ROOT, "assets")
os.makedirs(assets, exist_ok=True)
with open(os.path.join(assets, "icon-512.png"), "wb") as handle:
    handle.write(render(512))

print("Nova AI icons generated")
