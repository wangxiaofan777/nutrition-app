#!/usr/bin/env python3
"""生成 tabBar 占位图标（81x81 RGBA PNG，无第三方依赖）。上线前可替换为设计稿图标。"""
import struct, zlib, math, os

SIZE = 81
GRAY = (156, 163, 175, 255)   # #9CA3AF
GREEN = (22, 163, 74, 255)    # #16A34A
CLEAR = (0, 0, 0, 0)

def new_canvas():
    return [[CLEAR for _ in range(SIZE)] for _ in range(SIZE)]

def fill_circle(buf, cx, cy, r, color):
    for y in range(SIZE):
        for x in range(SIZE):
            if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                buf[y][x] = color

def ring(buf, cx, cy, r, thick, color):
    for y in range(SIZE):
        for x in range(SIZE):
            d = math.hypot(x - cx, y - cy)
            if r - thick / 2 <= d <= r + thick / 2:
                buf[y][x] = color

def rounded_rect(buf, x0, y0, x1, y1, rad, color):
    for y in range(SIZE):
        for x in range(SIZE):
            if x0 <= x <= x1 and y0 <= y <= y1:
                dx = max(x0 + rad - x, x - (x1 - rad), 0)
                dy = max(y0 + rad - y, y - (y1 - rad), 0)
                if dx * dx + dy * dy <= rad * rad:
                    buf[y][x] = color
                elif dx == 0 and dy == 0:
                    buf[y][x] = color

def icon_home(color):
    # 今日：圆盘（餐盘）
    b = new_canvas()
    ring(b, 40, 40, 24, 7, color)
    fill_circle(b, 40, 40, 6, color)
    return b

def icon_log(color):
    # 记录：三条横线
    b = new_canvas()
    rounded_rect(b, 14, 18, 66, 26, 4, color)
    rounded_rect(b, 14, 37, 66, 45, 4, color)
    rounded_rect(b, 14, 56, 52, 64, 4, color)
    return b

def icon_report(color):
    # 报告：柱状图
    b = new_canvas()
    rounded_rect(b, 14, 44, 26, 68, 3, color)
    rounded_rect(b, 34, 26, 46, 68, 3, color)
    rounded_rect(b, 54, 12, 66, 68, 3, color)
    return b

def icon_mine(color):
    # 我的：人像
    b = new_canvas()
    fill_circle(b, 40, 28, 13, color)
    rounded_rect(b, 18, 46, 62, 74, 16, color)
    return b

def write_png(path, buf):
    raw = b""
    for row in buf:
        raw += b"\x00" + b"".join(struct.pack("4B", *px) for px in row)
    def chunk(tag, data):
        c = struct.pack(">I", len(data)) + tag + data
        return c + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", SIZE, SIZE, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)

OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "static", "tab")
os.makedirs(OUT, exist_ok=True)
icons = {"home": icon_home, "log": icon_log, "report": icon_report, "mine": icon_mine}
for name, fn in icons.items():
    write_png(os.path.join(OUT, f"{name}.png"), fn(GRAY))
    write_png(os.path.join(OUT, f"{name}-active.png"), fn(GREEN))
print("icons written to", os.path.abspath(OUT))
