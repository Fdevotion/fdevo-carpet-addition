"""生成 FCA 模组封面：大海底色 + 居中 FCA 字母。

用法：python tools/make_icon.py <输出路径> [variant] [preview]
variant: final（默认）| waves | tropics | deep
绘制在 512x512 再缩小到 128x128，边缘更干净。
"""

import math
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

S = 512
OUT_SIZE = 128
FONT_CANDIDATES = [
    "C:/Windows/Fonts/arialbd.ttf",
    "C:/Windows/Fonts/seguisb.ttf",
    "C:/Windows/Fonts/bahnschrift.ttf",
]

BASE_STOPS = {
    "final": [(0.00, (118, 224, 244)), (0.28, (52, 174, 214)), (0.62, (20, 116, 172)), (1.00, (8, 52, 96))],
    "tropics": [(0.00, (128, 232, 240)), (0.30, (56, 196, 222)), (0.62, (24, 140, 190)), (1.00, (8, 62, 112))],
    "deep": [(0.00, (58, 156, 200)), (0.40, (20, 96, 150)), (0.75, (9, 52, 92)), (1.00, (4, 22, 44))],
    "waves": [(0.00, (96, 214, 240)), (0.34, (40, 156, 204)), (0.70, (14, 88, 140)), (1.00, (5, 38, 70))],
}

WAVE_BANDS = {
    "final": [(0.22, (120, 226, 244, 70)), (0.38, (58, 182, 222, 82)),
              (0.54, (28, 132, 186, 95)), (0.70, (14, 82, 138, 105)),
              (0.86, (7, 46, 88, 115))],
    "tropics": [(0.30, (86, 214, 236, 60)), (0.45, (46, 176, 214, 70)),
                (0.60, (24, 132, 184, 80)), (0.75, (12, 92, 146, 90)),
                (0.90, (7, 58, 104, 100))],
    "deep": [(0.35, (40, 120, 170, 60)), (0.55, (22, 88, 138, 70)),
             (0.75, (10, 56, 98, 85)), (0.92, (5, 34, 66, 95))],
    "waves": [(0.25, (104, 214, 240, 55)), (0.42, (52, 168, 214, 65)),
              (0.58, (26, 122, 176, 78)), (0.74, (14, 82, 134, 88)),
              (0.90, (8, 48, 92, 100))],
}

WAVE_ROWS = {"final": 7, "tropics": 6, "deep": 5, "waves": 7}


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def gradient(size, stops):
    img = Image.new("RGB", (size, size))
    d = ImageDraw.Draw(img)
    for y in range(size):
        t = y / (size - 1)
        c = stops[-1][1]
        for i in range(len(stops) - 1):
            if stops[i][0] <= t <= stops[i + 1][0]:
                u = (t - stops[i][0]) / max(1e-6, stops[i + 1][0] - stops[i][0])
                c = lerp(stops[i][1], stops[i + 1][1], u)
                break
        d.line([(0, y), (size, y)], fill=c)
    return img


def wave_pts(y0, amp, freq, phase, steps=S // 2):
    pts = []
    for i in range(steps + 1):
        x = i * (S / steps)
        y = y0 + amp * math.sin(freq * (x / S) * 2 * math.pi + phase)
        pts.append((x, y))
    return pts


def paint_waves(base, variant, vignette=80):
    """在底色上叠一层层的波浪（由浅到深），再压暗四角做出纵深。"""
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    random.seed(7)

    bands = WAVE_BANDS.get(variant, WAVE_BANDS["final"])
    rows = WAVE_ROWS.get(variant, 7)

    for idx, (depth, color) in enumerate(bands):
        y0 = depth * S
        amp = 10 + idx * 4 + rows
        freq = 1.4 + idx * 0.28
        phase = idx * 1.9
        pts = wave_pts(y0, amp, freq, phase)
        # 波浪下面的水体压暗一点，做出层次
        d.polygon(pts + [(S, S), (0, S)], fill=color)

    # 泡沫 / 浪尖高光
    for idx in range(rows):
        y0 = (0.22 + idx * 0.115) * S
        amp = 8 + idx * 3
        freq = 1.2 + idx * 0.3
        phase = idx * 2.1 + 0.6
        pts = wave_pts(y0, amp, freq, phase)
        alpha = max(30, 110 - idx * 12)
        d.line(pts, fill=(255, 255, 255, alpha), width=max(2, 5 - idx // 2), joint="curve")
        for seg in range(3):
            start = 0.15 + seg * 0.28 + idx * 0.04
            a, b = int(start * len(pts)), int((start + 0.12) * len(pts))
            if 0 <= a < b < len(pts):
                d.line(pts[a:b], fill=(255, 255, 255, min(200, alpha + 80)),
                       width=max(3, 7 - idx // 2), joint="curve")

    # 水面反光小点
    for _ in range(70):
        x = random.uniform(0, S)
        y = random.uniform(0, S * 0.55)
        r = random.uniform(1.5, 4.0)
        a = random.randint(60, 150)
        d.ellipse([x - r, y - r * 0.6, x + r, y + r * 0.6], fill=(255, 255, 255, a))

    out = Image.alpha_composite(base.convert("RGBA"), layer)

    # 边缘压暗，增加纵深
    vig = Image.new("L", (S, S), 0)
    ImageDraw.Draw(vig).ellipse([-S * 0.25, -S * 0.30, S * 1.25, S * 1.30], fill=255)
    vig = vig.filter(ImageFilter.GaussianBlur(S * 0.10))
    dark = Image.new("RGBA", (S, S), (3, 24, 44, 255))
    dark.putalpha(Image.eval(vig, lambda v: vignette - int(v * vignette / 255)))
    return Image.alpha_composite(out, dark)


def pick_font():
    for path in FONT_CANDIDATES:
        try:
            ImageFont.truetype(path, 40)
            return path
        except OSError:
            continue
    raise RuntimeError("no usable bold font found")


def draw_text(img):
    """居中 FCA：白到浅青的渐变字面 + 深海军蓝描边 + 投影，字母间距手动控制。"""
    font_path = pick_font()
    text = "FCA"
    probe = ImageFont.truetype(font_path, 200)
    d = ImageDraw.Draw(Image.new("RGBA", (1, 1)))

    # 先按目标宽度算字号（含字间距）
    target_w = S * 0.78
    tracking_ratio = 0.06
    widths = [d.textbbox((0, 0), ch, font=probe)[2] - d.textbbox((0, 0), ch, font=probe)[0] for ch in text]
    unit = sum(widths) + probe.size * tracking_ratio * (len(text) - 1)
    size = int(200 * target_w / unit)
    font = ImageFont.truetype(font_path, size)
    tracking = size * tracking_ratio

    widths = [d.textbbox((0, 0), ch, font=font, stroke_width=0)[2] for ch in text]
    total = sum(widths) + tracking * (len(text) - 1)
    x = (S - total) / 2
    bbox = d.textbbox((0, 0), text, font=font, stroke_width=0)
    y = (S - (bbox[3] - bbox[1])) / 2 - bbox[1]
    stroke = max(4, size // 11)

    # 描边层
    outline = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    od = ImageDraw.Draw(outline)
    cx = x
    for ch, w in zip(text, widths):
        od.text((cx, y), ch, font=font, fill=(6, 30, 54, 255),
                stroke_width=stroke, stroke_fill=(6, 30, 54, 255))
        cx += w + tracking

    # 字面层：白 → 极浅青的竖向渐变
    face_mask = Image.new("L", (S, S), 0)
    fd = ImageDraw.Draw(face_mask)
    cx = x
    for ch, w in zip(text, widths):
        fd.text((cx, y), ch, font=font, fill=255)
        cx += w + tracking

    top = bbox[1] + y
    bottom = bbox[3] + y
    grad = Image.new("RGBA", (1, S))
    for yy in range(S):
        t = min(1.0, max(0.0, (yy - top) / max(1.0, bottom - top)))
        if t < 0.45:
            px = (255, 255, 255, 255)
        else:
            k = (t - 0.45) / 0.55
            px = (int(round(255 + (222 - 255) * k)), int(round(255 + (246 - 255) * k)), 255, 255)
        grad.putpixel((0, yy), px)
    grad = grad.resize((S, S))
    face = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    face.paste(grad, (0, 0), face_mask)

    # 投影：描边层模糊后下移一点
    shadow_alpha = outline.getchannel("A").filter(ImageFilter.GaussianBlur(S * 0.010))
    shadow_alpha = shadow_alpha.point(lambda a: int(a * 0.55))
    shadow = Image.new("RGBA", (S, S), (2, 16, 30, 255))
    shadow.putalpha(shadow_alpha)
    shifted = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shifted.paste(shadow, (0, int(S * 0.012)))

    out = Image.alpha_composite(img, shifted)
    out = Image.alpha_composite(out, outline)
    return Image.alpha_composite(out, face)


def main():
    out_path = sys.argv[1] if len(sys.argv) > 1 else "icon.png"
    variant = sys.argv[2] if len(sys.argv) > 2 else "final"

    img = gradient(S, BASE_STOPS.get(variant, BASE_STOPS["final"]))
    img = paint_waves(img, variant)
    img = draw_text(img)

    if len(sys.argv) > 3 and sys.argv[3] == "preview":
        # 预览：512 大图 + 128 实际尺寸各存一份
        img.convert("RGB").save(out_path, "PNG", optimize=True)
        small = img.convert("RGB").resize((OUT_SIZE, OUT_SIZE), Image.LANCZOS)
        small.save(out_path.replace(".png", "_128.png"), "PNG", optimize=True)
        print(f"saved preview {out_path} (512) + 128px, variant={variant}")
        return

    img = img.convert("RGB").resize((OUT_SIZE, OUT_SIZE), Image.LANCZOS)
    img.save(out_path, "PNG", optimize=True)
    print(f"saved {out_path} {img.size} variant={variant}")


if __name__ == "__main__":
    main()
