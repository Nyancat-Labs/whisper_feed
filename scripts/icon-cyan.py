#!/usr/bin/env python3
"""
A touch of cyan for Whisper's blue artwork (Szept 578, for the Expressive
overhaul). Only blue pixels move, and the lighter a pixel is the further it
moves towards cyan, so the deep base stays and the highlights brighten.

    python3 -I scripts/icon-cyan.py mockup [--shift 18 --lift 0.04]
        writes docs/design/icons-cyan-{dark,light}.png: now / touch / more
    python3 -I scripts/icon-cyan.py apply --shift 18 --lift 0.04 NAME ...
        recolours res/drawable-*/NAME.png in place (all densities)

Mock-ups of 1 December 2026: docs/design/2026-12-01-icons-cyan-*.png.
Needs Pillow.
"""
import argparse
import colorsys
import glob
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
MOCKUP_ICONS = ["ic_brand_mark", "ic_glance_weather_cloudy", "ic_glance_weather_partly_cloudy",
                "ic_glance_weather_rain", "ic_glance_sunrise", "ic_glance_weather_clear_night"]


def tint(im: Image.Image, shift: float, lift: float) -> Image.Image:
    im = im.convert("RGBA")
    out = []
    for r, g, b, a in im.getdata():
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        hd = h * 360
        if a and 180 <= hd <= 245 and s > 0.25:
            light = max(0.0, min(1.0, (g / 255 - 0.25) / 0.5))
            hd = max(185.0, hd - shift * light)
            v = min(1.0, v * (1 + lift * light))
            r2, g2, b2 = colorsys.hsv_to_rgb(hd / 360, s, v)
            out.append((int(r2 * 255), int(g2 * 255), int(b2 * 255), a))
        else:
            out.append((r, g, b, a))
    n = Image.new("RGBA", im.size)
    n.putdata(out)
    return n


def mockup(shift: float, lift: float):
    rows = [("Now", 0, 0), ("A touch of cyan", shift, lift), ("More cyan", shift * 5 / 3, lift * 2)]
    cell = 150
    width, height = len(MOCKUP_ICONS) * cell + 230, len(rows) * cell + 20
    font = ImageFont.truetype(str(RES / "font/inter_medium.ttf"), 20)
    for name, bg, fg in [("dark", (15, 15, 20), (220, 220, 230)), ("light", (250, 249, 252), (40, 40, 50))]:
        sheet = Image.new("RGBA", (width, height), bg)
        d = ImageDraw.Draw(sheet)
        for ri, (label, sh, lf) in enumerate(rows):
            y = 10 + ri * cell
            d.text((12, y + cell // 2 - 12), label, fill=fg, font=font)
            for ci, icon in enumerate(MOCKUP_ICONS):
                im = Image.open(RES / f"drawable-xxxhdpi/{icon}.png")
                if sh:
                    im = tint(im, sh, lf)
                im.thumbnail((118, 118), Image.LANCZOS)
                sheet.alpha_composite(im, (230 + ci * cell + (cell - im.width) // 2, y + (cell - im.height) // 2))
        out = ROOT / f"docs/design/icons-cyan-{name}.png"
        sheet.convert("RGB").save(out)
        print(out)


def apply(shift: float, lift: float, names):
    for name in names:
        files = glob.glob(str(RES / f"drawable-*/{name}.png"))
        for f in files:
            tint(Image.open(f), shift, lift).save(f)
        print(f"{name}: {len(files)} files")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["mockup", "apply"])
    ap.add_argument("names", nargs="*")
    ap.add_argument("--shift", type=float, default=18)
    ap.add_argument("--lift", type=float, default=0.04)
    a = ap.parse_args()
    mockup(a.shift, a.lift) if a.mode == "mockup" else apply(a.shift, a.lift, a.names)
