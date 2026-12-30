#!/usr/bin/env python3
"""
Custom Watchface Generator (240x296) for Outro Smartwatch LM-01.
Generates high-contrast 240x296 PNG backgrounds & previews designed to pair with
Outro LM-01's built-in "Custom Watch Face / Wallpaper" slot (where the watch
overlays its own digital clock on top of your 240x296 image).
"""

from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

W, H = 240, 296


def load_font(size: int, bold: bool = True) -> ImageFont.ImageFont:
    candidates = [
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    ]
    for p in candidates:
        if Path(p).exists():
            return ImageFont.truetype(p, size=size)
    return ImageFont.load_default()


def draw_centered_text(draw: ImageDraw.ImageDraw, y: int, text: str, font: ImageFont.ImageFont, fill) -> None:
    bbox = draw.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    draw.text(((W - tw) // 2, y), text, font=font, fill=fill)


def wf_moto_cockpit() -> Image.Image:
    """High-contrast dark riding cockpit with top clock clearance."""
    img = Image.new("RGB", (W, H), (4, 8, 15))
    d = ImageDraw.Draw(img)

    # Subtle carbon diagonal lines
    for i in range(-H, W + H, 16):
        d.line([(i, 0), (i + H, H)], fill=(12, 18, 28), width=2)

    # Outer emerald bezel ring
    d.rounded_rectangle([6, 6, W - 6, H - 6], radius=28, outline=(34, 229, 139), width=3)
    # Top zone left clean for Outro LM-01's built-in clock overlay
    d.rounded_rectangle([16, 16, W - 16, 118], radius=16, fill=(8, 15, 26), outline=(24, 42, 62), width=1)

    # Bottom MotoNav Rider badge
    d.rounded_rectangle([16, 132, W - 16, 268], radius=18, fill=(9, 19, 32), outline=(34, 229, 139), width=2)
    cx, cy = W // 2, 188
    d.polygon([(cx, cy - 34), (cx + 26, cy + 20), (cx, cy + 6), (cx - 26, cy + 20)], fill=(34, 229, 139))
    draw_centered_text(d, 228, "MOTONAV RIDER", load_font(15, True), (248, 250, 252))
    draw_centered_text(d, 248, "OUTRO LM-01", load_font(11, False), (148, 163, 184))
    return img


def wf_beeline_compass() -> Image.Image:
    """Beeline-inspired circular radar ring on pure black."""
    img = Image.new("RGB", (W, H), (2, 4, 8))
    d = ImageDraw.Draw(img)

    cx, cy = W // 2, 196
    for r, col in [(74, (22, 34, 50)), (56, (30, 58, 95)), (38, (16, 185, 129))]:
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=col, width=2)

    # Compass ticks
    d.text((cx - 5, cy - 88), "N", font=load_font(13, True), fill=(56, 189, 248))
    d.polygon([(cx, cy - 26), (cx + 18, cy + 16), (cx, cy + 5), (cx - 18, cy + 16)], fill=(56, 189, 248))
    draw_centered_text(d, 16, "BEELINE MODE", load_font(12, True), (56, 189, 248))
    return img


def wf_amber_tachometer() -> Image.Image:
    """Sportbike amber/orange racing cluster theme."""
    img = Image.new("RGB", (W, H), (10, 6, 4))
    d = ImageDraw.Draw(img)

    d.rounded_rectangle([6, 6, W - 6, H - 6], radius=28, outline=(245, 158, 11), width=3)
    # RPM arc at bottom
    for idx in range(14):
        x0 = 22 + idx * 14
        bar_h = 18 + (idx * 3 if idx < 10 else 30)
        col = (239, 68, 68) if idx >= 11 else ((245, 158, 11) if idx >= 7 else (34, 197, 94))
        d.rounded_rectangle([x0, 260 - bar_h, x0 + 9, 260], radius=3, fill=col)

    draw_centered_text(d, 148, "RIDE SAFE", load_font(20, True), (251, 191, 36))
    draw_centered_text(d, 176, "TURN-BY-TURN READY", load_font(11, True), (217, 119, 6))
    return img


def wf_cyber_grid() -> Image.Image:
    """Neon cyan/magenta cyberpunk grid."""
    img = Image.new("RGB", (W, H), (7, 5, 20))
    d = ImageDraw.Draw(img)

    # Perspective grid at bottom
    horizon = 175
    for x in range(-120, W + 140, 28):
        d.line([(W // 2, horizon), (x, H)], fill=(56, 189, 248), width=1)
    for y in [182, 194, 210, 232, 260, 290]:
        d.line([(0, y), (W, y)], fill=(168, 85, 247), width=1)

    d.rounded_rectangle([8, 8, W - 8, H - 8], radius=26, outline=(236, 72, 153), width=2)
    draw_centered_text(d, 142, "LM-01 // CYBER", load_font(15, True), (34, 211, 238))
    return img


def generate_watchfaces(out_dir: Path) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    faces = [
        ("wf_moto_cockpit_240x296", wf_moto_cockpit()),
        ("wf_beeline_compass_240x296", wf_beeline_compass()),
        ("wf_amber_tachometer_240x296", wf_amber_tachometer()),
        ("wf_cyber_grid_240x296", wf_cyber_grid()),
    ]

    sheet = Image.new("RGB", (W * 4 + 50, H + 20), (10, 14, 20))
    for i, (name, im) in enumerate(faces):
        im.save(out_dir / f"{name}.png")
        sheet.paste(im, (10 + i * (W + 10), 10))
    sheet.save(out_dir / "watchfaces_preview_sheet.png")
    print(f"Generated {len(faces)} custom watchfaces in {out_dir}")


if __name__ == "__main__":
    target = Path(__file__).resolve().parent.parent / "assets" / "watchfaces"
    generate_watchfaces(target)
