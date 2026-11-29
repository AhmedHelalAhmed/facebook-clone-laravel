#!/usr/bin/env python3
"""
Generates anti-aliased SETIFBOOK Lite (سطيف 19) Android launcher icons
across mdpi, hdpi, xhdpi, xxhdpi, xxxhdpi + Adaptive Icon foreground.
"""
import math
import os
from PIL import Image, ImageDraw

BASE_DIR = os.path.dirname(os.path.abspath(__file__))

DENSITIES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}


def star_points(cx, cy, r_outer, r_inner):
    pts = []
    for i in range(10):
        angle = math.radians(-90 + i * 36)
        r = r_outer if i % 2 == 0 else r_inner
        pts.append((cx + r * math.cos(angle), cy + r * math.sin(angle)))
    return pts


def draw_emblem(draw, size, inset=0.0):
    s = size
    pad = s * inset
    w = s - 2 * pad

    # Outer Sétif Arch
    arch_w = max(2, int(w * 0.085))
    ax1 = pad + w * 0.22
    ay1 = pad + w * 0.16
    ax2 = pad + w * 0.78
    ay2 = pad + w * 0.72
    mid_y = (ay1 + ay2) * 0.5
    draw.arc([ax1, ay1, ax2, ay1 + (ax2 - ax1)], start=180, end=360, fill=(255, 255, 255, 255), width=arch_w)
    leg_top = ay1 + (ax2 - ax1) * 0.5
    leg_bottom = pad + w * 0.74
    draw.line([(ax1 + arch_w * 0.48, leg_top), (ax1 + arch_w * 0.48, leg_bottom)], fill=(255, 255, 255, 255), width=arch_w)
    draw.line([(ax2 - arch_w * 0.48, leg_top), (ax2 - arch_w * 0.48, leg_bottom)], fill=(255, 255, 255, 255), width=arch_w)

    # Gold High-Plateaus Fountain Base Line
    base_y = leg_bottom
    draw.rounded_rectangle(
        [pad + w * 0.15, base_y - arch_w * 0.35, pad + w * 0.85, base_y + arch_w * 0.45],
        radius=arch_w * 0.4,
        fill=(252, 211, 77, 255),
    )

    # Algerian Crimson Star in Center of Arch
    cx = s * 0.5
    cy = pad + w * 0.50
    pts = star_points(cx, cy, w * 0.145, w * 0.06)
    draw.polygon(pts, fill=(210, 16, 52, 255))

    # Gold "LITE" pill accent at bottom
    pill_top = pad + w * 0.80
    pill_bot = pad + w * 0.91
    draw.rounded_rectangle(
        [pad + w * 0.30, pill_top, pad + w * 0.70, pill_bot],
        radius=(pill_bot - pill_top) * 0.5,
        fill=(217, 119, 6, 255),
    )


def render_icon(target_px, circular=False, foreground_only=False):
    scale = 4
    s = target_px * scale
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    if not foreground_only:
        if circular:
            draw.ellipse([s * 0.03, s * 0.03, s * 0.97, s * 0.97], fill=(0, 107, 56, 255))
            draw.ellipse([s * 0.05, s * 0.05, s * 0.95, s * 0.95], outline=(252, 211, 77, 130), width=max(2, int(s * 0.02)))
        else:
            r = int(s * 0.22)
            draw.rounded_rectangle([s * 0.03, s * 0.03, s * 0.97, s * 0.97], radius=r, fill=(0, 107, 56, 255))
            draw.rounded_rectangle([s * 0.05, s * 0.05, s * 0.95, s * 0.95], radius=int(r * 0.9), outline=(252, 211, 77, 130), width=max(2, int(s * 0.02)))

    draw_emblem(draw, s, inset=0.18 if foreground_only else 0.04)
    return img.resize((target_px, target_px), Image.Resampling.LANCZOS)


def main():
    for folder, px in DENSITIES.items():
        out_dir = os.path.join(BASE_DIR, "res", folder)
        os.makedirs(out_dir, exist_ok=True)
        render_icon(px, circular=False).save(os.path.join(out_dir, "ic_launcher.png"), "PNG", optimize=True)
        render_icon(px, circular=True).save(os.path.join(out_dir, "ic_launcher_round.png"), "PNG", optimize=True)

    fg_dir = os.path.join(BASE_DIR, "res", "mipmap-xxxhdpi")
    render_icon(432, foreground_only=True).save(os.path.join(fg_dir, "ic_launcher_foreground.png"), "PNG", optimize=True)
    print("Generated all SETIFBOOK Lite launcher icons successfully.")


if __name__ == "__main__":
    main()
