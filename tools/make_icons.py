#!/usr/bin/env python3
"""Generate StrokeTally icons, adaptive mipmaps and the Play feature graphic (emerald + gold).

Emblem: a cream scorecard with an emerald header band and emerald/gold score rows, a gold
flagstick with pennant and a white golf ball — drawn at 3× and downsampled.

Outputs:
  downloads/golfscorecard-icon-512.png            (512×512 Play Console icon)
  downloads/golfscorecard-icon-1024.png           (1024×1024 iOS AppIcon, no alpha)
  downloads/golfscorecard-feature-1024x500.png    (1024×500 Play feature graphic)
  golfscorecard-repo/app/src/main/res/mipmap-{mdpi..xxxhdpi}/ic_launcher.png,
      ic_launcher_round.png, ic_launcher_foreground.png
  golfscorecard-ios-repo/GolfScorecard/Assets.xcassets/AppIcon.appiconset/AppIcon.png
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(HERE)
WS = os.path.dirname(REPO)
DOWNLOADS = os.path.join(WS, "downloads")
RES = os.path.join(REPO, "app", "src", "main", "res")
IOS_ICON = os.path.join(WS, "golfscorecard-ios-repo", "GolfScorecard", "Assets.xcassets", "AppIcon.appiconset", "AppIcon.png")

EMERALD_DEEP = (0x0A, 0x3A, 0x26)
EMERALD = (0x0E, 0x4B, 0x32)
EMERALD_MID = (0x13, 0x5D, 0x3E)
GREEN_LINE = (0x8F, 0xD2, 0xB4)
GOLD = (0xD8, 0xB8, 0x6A)
GOLD_HI = (0xEB, 0xD7, 0xA2)
GOLD_DK = (0xB8, 0x93, 0x3B)
CREAM = (0xFA, 0xF8, 0xF3)
INK = (0x1F, 0x29, 0x37)
WHITE = (0xFF, 0xFF, 0xFF)

FONT_SERIF_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSerif-Bold.ttf"
FONT_SANS_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
FONT_SANS = "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
FONT_CJK = "/usr/share/fonts/pickle-hwp/NotoSansCJKkr-Regular.ttf"


def emerald_bg(w, h, light_xy=(0.2, 0.1)):
    y, x = np.mgrid[0:h, 0:w].astype(np.float32)
    t = np.clip((x / max(1, w) * 0.45 + y / max(1, h) * 0.75), 0, 1)[..., None]
    c0 = np.array(EMERALD_MID, np.float32)
    c1 = np.array(EMERALD, np.float32)
    c2 = np.array(EMERALD_DEEP, np.float32)
    lo = np.clip(t / 0.5, 0, 1)
    hi = np.clip((t - 0.5) / 0.5, 0, 1)
    col = c0 + (c1 - c0) * lo
    col = col + (c2 - col) * hi
    img = Image.fromarray(np.clip(col, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    cx, cy = light_xy[0] * w, light_xy[1] * h
    r = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / (max(w, h) * 0.62)
    glow = np.clip(1.0 - r, 0, 1) ** 2 * 40.0
    glow_rgba = Image.fromarray(
        np.dstack([np.full((h, w), 248, np.uint8), np.full((h, w), 240, np.uint8),
                   np.full((h, w), 220, np.uint8), np.clip(glow, 0, 255).astype(np.uint8)]), "RGBA")
    img.alpha_composite(glow_rgba)
    return img


def emblem(size: int) -> Image.Image:
    """Cream scorecard + gold flagstick + white ball on a transparent canvas (canonical 1000)."""
    S = 3
    C = 1000 * S
    layer = Image.new("RGBA", (C, C), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)

    def sc(v):
        return v * S

    # ── Flagstick + pennant (behind the card top-right) ─────────────────────
    d.line([(750 * S, 250 * S), (750 * S, 70 * S)], fill=GOLD + (255,), width=int(16 * S))
    d.ellipse([750 * S - 20 * S, 46 * S - 20 * S, 750 * S + 20 * S, 46 * S + 20 * S], fill=GOLD_HI + (255,))
    d.polygon([(750 * S, 82 * S), (900 * S, 126 * S), (750 * S, 170 * S)], fill=GOLD + (255,))

    # ── Scorecard body ──────────────────────────────────────────────────────
    card = [170 * S, 220 * S, 830 * S, 840 * S]
    d.rounded_rectangle(card, radius=64 * S, fill=CREAM + (255,), outline=GOLD_DK + (255,), width=int(10 * S))
    # header band (emerald, top corners rounded, bottom square)
    d.rounded_rectangle([170 * S, 220 * S, 830 * S, 360 * S], radius=64 * S, fill=EMERALD_MID + (255,))
    d.rectangle([170 * S, 292 * S, 830 * S, 360 * S], fill=EMERALD_MID + (255,))
    d.rectangle([170 * S, 356 * S, 830 * S, 366 * S], fill=GOLD + (255,))
    # header dots (4 columns)
    for i in range(4):
        cx = 170 + (660 / 4) * (i + 0.5)
        d.rounded_rectangle([(cx - 22) * S, 276 * S, (cx + 22) * S, 306 * S], radius=10 * S, fill=GOLD_HI + (255,))

    # grid rows
    f_big = ImageFont.truetype(FONT_SANS_BOLD, int(128 * S))
    f_sub = ImageFont.truetype(FONT_SANS_BOLD, int(102 * S))
    rows = [["4", "3", "5", "4"], ["5", "4", "3", "5"]]
    cell_w = 660 / 4
    row_ys = [460, 610]
    for r, cells in enumerate(rows):
        cy = row_ys[r]
        if r == 1:
            # light emerald row stripe
            d.rectangle([186 * S, (cy - 78) * S, 814 * S, (cy + 78) * S], fill=(0xE3, 0xEF, 0xE6, 255))
        for i, txt in enumerate(cells):
            cx = 170 + cell_w * (i + 0.5)
            bb = d.textbbox((0, 0), txt, font=f_big)
            d.text((cx * S - (bb[2] - bb[0]) / 2, cy * S - (bb[3] - bb[1]) / 2 - bb[1]), txt, font=f_big, fill=INK + (255,))
        if r == 0:
            d.line([(200 * S, (cy + 86) * S), (800 * S, (cy + 86) * S)], fill=(0xD8, 0xCF, 0xB8, 255), width=int(4 * S))

    # bottom emerald subtotal row: E · +1 · E · -1
    d.rounded_rectangle([186 * S, 690 * S, 814 * S, 812 * S], radius=34 * S, fill=EMERALD + (255,))
    totals = ["E", "+1", "E", "-1"]
    for i, txt in enumerate(totals):
        cx = 170 + cell_w * (i + 0.5)
        bb = d.textbbox((0, 0), txt, font=f_sub)
        d.text((cx * S - (bb[2] - bb[0]) / 2, 751 * S - (bb[3] - bb[1]) / 2 - bb[1]), txt, font=f_sub, fill=GOLD_HI + (255,))

    # ── Golf ball (bottom-right, overlapping the card corner) ───────────────
    bx, by, br = 902, 892, 78
    d.ellipse([(bx - br - 10) * S, (by - br - 10) * S, (bx + br + 10) * S, (by + br + 10) * S], fill=EMERALD + (255,))
    d.ellipse([(bx - br) * S, (by - br) * S, (bx + br) * S, (by + br) * S], fill=WHITE + (255,))
    for (dx, dy) in [(-34, -30), (0, -44), (34, -24), (-40, 10), (-6, 6), (30, 16), (-20, 42), (18, 48)]:
        d.ellipse([(bx + dx - 9) * S, (by + dy - 9) * S, (bx + dx + 9) * S, (by + dy + 9) * S], fill=(0xD4, 0xDC, 0xD7, 255))

    return layer.resize((size, size), Image.LANCZOS)


def icon(size: int, rounded: bool = False, circle: bool = False) -> Image.Image:
    big = 4
    W = size * big
    bg = emerald_bg(W, W)
    # gold inner frame
    d = ImageDraw.Draw(bg)
    inset = int(W * 0.055)
    d.rounded_rectangle([inset, inset, W - inset, W - inset], radius=int(W * 0.10), outline=GOLD + (255,), width=int(W * 0.012))
    # emblem centered, occupying 70% of the canvas
    es = int(W * 0.70)
    em = emblem(es)
    bg.alpha_composite(em, ((W - es) // 2, (W - es) // 2 - int(W * 0.01)))
    img = bg.resize((size, size), Image.LANCZOS)
    if circle:
        mask = Image.new("L", (size * 4, size * 4), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, size * 4 - 1, size * 4 - 1], fill=255)
        mask = mask.resize((size, size), Image.LANCZOS)
        out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        out.paste(img, (0, 0), mask)
        return out
    if rounded:
        mask = Image.new("L", (size * 4, size * 4), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, size * 4 - 1, size * 4 - 1], radius=int(size * 4 * 0.22), fill=255)
        mask = mask.resize((size, size), Image.LANCZOS)
        out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        out.paste(img, (0, 0), mask)
        return out
    return img


def foreground(size: int) -> Image.Image:
    """Adaptive-icon foreground: transparent canvas, emblem inside the 66/108 safe zone."""
    big = 4
    W = size * big
    layer = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    es = int(W * 0.58)
    em = emblem(es)
    layer.alpha_composite(em, ((W - es) // 2, (W - es) // 2))
    return layer.resize((size, size), Image.LANCZOS)


def feature() -> Image.Image:
    W, H = 1024, 500
    big = 2
    img = emerald_bg(W * big, H * big, light_xy=(0.12, 0.2))
    d = ImageDraw.Draw(img)
    # decorative gold arc rings on the right
    for r, wdt in [(300, 3), (360, 2)]:
        d.ellipse([(W - 40 - r) * big, (H / 2 - r) * big, (W - 40 + r) * big, (H / 2 + r) * big], outline=GOLD + (70,), width=wdt * big)

    es = 360 * big
    em = emblem(es)
    img.alpha_composite(em, (52 * big, (H - 360) // 2 * big))

    f_title = ImageFont.truetype(FONT_SERIF_BOLD, 96 * big)
    f_sub = ImageFont.truetype(FONT_SANS_BOLD, 36 * big)
    f_body = ImageFont.truetype(FONT_SANS, 23 * big)
    f_kr = ImageFont.truetype(FONT_CJK, 23 * big)

    x = 448 * big
    d.text((x, 92 * big), "StrokeTally", font=f_title, fill=WHITE + (255,))
    d.text((x + 4 * big, 208 * big), "Golf Scorecard & Stats", font=f_sub, fill=GOLD_HI + (255,))
    d.rectangle([x + 4 * big, 262 * big, x + 120 * big, 268 * big], fill=GOLD + (255,))
    d.text((x + 4 * big, 292 * big), "Net score vs par · Shots to Green", font=f_body, fill=(0xDF, 0xEC, 0xE2, 255))
    d.text((x + 4 * big, 326 * big), "GIR · Fairways · 3-putt · Trending stats", font=f_body, fill=(0xDF, 0xEC, 0xE2, 255))
    d.text((x + 4 * big, 360 * big), "241 California courses · EN / ", font=f_body, fill=(0xDF, 0xEC, 0xE2, 255))
    w_en = d.textlength("241 California courses · EN / ", font=f_body)
    d.text((x + 4 * big + w_en, 360 * big), "한국어", font=f_kr, fill=(0xDF, 0xEC, 0xE2, 255))
    return img.resize((W, H), Image.LANCZOS)


def main():
    os.makedirs(DOWNLOADS, exist_ok=True)
    # Play / store icons (opaque, RGB)
    i1024 = icon(1024).convert("RGB")
    i1024.save(os.path.join(DOWNLOADS, "golfscorecard-icon-1024.png"))
    i512 = icon(512).convert("RGB")
    i512.save(os.path.join(DOWNLOADS, "golfscorecard-icon-512.png"))
    feature().convert("RGB").save(os.path.join(DOWNLOADS, "golfscorecard-feature-1024x500.png"))

    # Android mipmaps
    dens = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, full in dens.items():
        d = os.path.join(RES, "mipmap-" + name)
        os.makedirs(d, exist_ok=True)
        icon(full, rounded=True).save(os.path.join(d, "ic_launcher.png"))
        icon(full, circle=True).save(os.path.join(d, "ic_launcher_round.png"))
        fg = int(full * 108 / 48)
        foreground(fg).save(os.path.join(d, "ic_launcher_foreground.png"))
    with open(os.path.join(RES, "values", "ic_launcher_background.xml"), "w") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="ic_launcher_background">#FF0E4B32</color>\n</resources>\n')

    # iOS AppIcon (opaque)
    if os.path.isdir(os.path.dirname(IOS_ICON)):
        os.makedirs(os.path.dirname(IOS_ICON), exist_ok=True)
        i1024.save(IOS_ICON)
    print("icons written")


if __name__ == "__main__":
    main()
