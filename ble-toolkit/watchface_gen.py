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


def draw_dot_grid(d: ImageDraw.ImageDraw, spacing: int = 12, color=(22, 24, 28)) -> None:
    for y in range(10, H - 6, spacing):
        for x in range(10, W - 6, spacing):
            d.point((x, y), fill=color)


def draw_dotted_circle(d: ImageDraw.ImageDraw, cx: int, cy: int, r: int, count: int, dot_r: int, color) -> None:
    import math
    for i in range(count):
        ang = (2 * math.pi * i) / count
        px = cx + r * math.cos(ang)
        py = cy + r * math.sin(ang)
        d.ellipse([px - dot_r, py - dot_r, px + dot_r, py + dot_r], fill=color)


def draw_dot_matrix_chevron(d: ImageDraw.ImageDraw, cx: int, cy: int, color, accent_red) -> None:
    """Draws a crisp Nothing-style dot-matrix navigation arrow."""
    pattern = [
        "....X....",
        "...XXX...",
        "..XX.XX..",
        ".XX...XX.",
        "XX.....XX",
        "....X....",
        "....X....",
        "....R....",
    ]
    step = 9
    ox = cx - (len(pattern[0]) * step) // 2
    oy = cy - (len(pattern) * step) // 2
    for r_i, row in enumerate(pattern):
        for c_i, ch in enumerate(row):
            if ch == ".":
                continue
            px = ox + c_i * step + step // 2
            py = oy + r_i * step + step // 2
            col = accent_red if ch == "R" else color
            d.ellipse([px - 3, py - 3, px + 3, py + 3], fill=col)


def wf_nothing_dot_moto() -> Image.Image:
    """Signature Nothing OS / CMF Watch black dot-matrix with red accent."""
    img = Image.new("RGB", (W, H), (3, 3, 5))
    d = ImageDraw.Draw(img)
    nothing_red = (215, 25, 32)
    off_white = (238, 240, 244)
    dim = (72, 76, 84)

    draw_dot_grid(d, spacing=12, color=(20, 22, 26))

    # Top industrial tag + iconic red dot (leaves middle-top clear for watch clock)
    d.ellipse([18, 18, 28, 28], fill=nothing_red)
    d.text((35, 16), "NTH // LM-01", font=load_font(12, True), fill=dim)
    d.text((W - 52, 16), "BT5.4", font=load_font(11, True), fill=dim)

    # Subtle dotted divider below clock zone
    for x in range(18, W - 18, 8):
        d.ellipse([x, 118, x + 2, 120], fill=(48, 52, 60))

    # Center dot-matrix navigation chevron inside dotted ring
    draw_dotted_circle(d, W // 2, 188, 54, 32, 1.8, (55, 58, 66))
    draw_dot_matrix_chevron(d, W // 2, 188, off_white, nothing_red)

    # Bottom technical pill
    d.rounded_rectangle([22, 254, W - 22, 280], radius=13, fill=(14, 15, 18), outline=(42, 45, 52), width=1)
    d.ellipse([34, 264, 40, 270], fill=nothing_red)
    draw_centered_text(d, 260, "MOTO NAV READY", load_font(11, True), off_white)
    return img


def wf_nothing_radar() -> Image.Image:
    """CMF Watch Pro inspired concentric dotted radar & red arc."""
    import math
    img = Image.new("RGB", (W, H), (2, 2, 4))
    d = ImageDraw.Draw(img)
    nothing_red = (215, 25, 32)
    off_white = (242, 244, 248)

    draw_dot_grid(d, spacing=14, color=(16, 18, 22))
    cx, cy = W // 2, 194

    # Concentric dotted rings
    draw_dotted_circle(d, cx, cy, 72, 40, 1.6, (44, 48, 56))
    draw_dotted_circle(d, cx, cy, 50, 28, 1.6, (76, 80, 90))

    # Red active arc at top-right of radar
    for deg in range(-70, 20, 6):
        rad = math.radians(deg)
        px = cx + 72 * math.cos(rad)
        py = cy + 72 * math.sin(rad)
        d.ellipse([px - 2.4, py - 2.4, px + 2.4, py + 2.4], fill=nothing_red)

    # Minimal geometric pointer
    d.polygon([(cx, cy - 26), (cx + 18, cy + 16), (cx, cy + 6), (cx - 18, cy + 16)], fill=off_white)
    d.ellipse([cx - 4, cy + 18, cx + 4, cy + 26], fill=nothing_red)

    d.text((18, 16), "CMF // MOTO", font=load_font(11, True), fill=(90, 95, 105))
    d.ellipse([W - 26, 18, W - 18, 26], fill=nothing_red)
    draw_centered_text(d, 274, "IP68 · 240x296", load_font(10, False), (84, 88, 96))
    return img


def wf_nothing_minimal_red() -> Image.Image:
    """Ultra-clean Nothing OS monochrome frame with red status pill."""
    img = Image.new("RGB", (W, H), (0, 0, 0))
    d = ImageDraw.Draw(img)
    nothing_red = (215, 25, 32)
    off_white = (240, 240, 240)

    # Outer fine white dotted border
    for x in range(14, W - 12, 10):
        d.point((x, 12), fill=(60, 60, 65))
        d.point((x, H - 12), fill=(60, 60, 65))
    for y in range(14, H - 12, 10):
        d.point((12, y), fill=(60, 60, 65))
        d.point((W - 12, y), fill=(60, 60, 65))

    # Red accent block at bottom half
    d.rounded_rectangle([20, 148, W - 20, 268], radius=22, fill=(14, 14, 16), outline=(38, 38, 42), width=1)
    d.rounded_rectangle([32, 162, 86, 180], radius=9, fill=nothing_red)
    d.text((40, 164), "LIVE", font=load_font(11, True), fill=(255, 255, 255))
    d.text((94, 164), "NOTHING STYLE", font=load_font(11, True), fill=(120, 124, 132))

    draw_dot_matrix_chevron(d, W // 2, 224, off_white, nothing_red)
    return img


def generate_watchfaces(out_dir: Path) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    faces = [
        ("wf_nothing_dot_moto_240x296", wf_nothing_dot_moto()),
        ("wf_nothing_radar_240x296", wf_nothing_radar()),
        ("wf_nothing_minimal_red_240x296", wf_nothing_minimal_red()),
        ("wf_moto_cockpit_240x296", wf_moto_cockpit()),
        ("wf_beeline_compass_240x296", wf_beeline_compass()),
        ("wf_amber_tachometer_240x296", wf_amber_tachometer()),
        ("wf_cyber_grid_240x296", wf_cyber_grid()),
    ]

    # Full sheet
    cols = 4
    rows = (len(faces) + cols - 1) // cols
    sheet = Image.new("RGB", (W * cols + (cols + 1) * 10, H * rows + (rows + 1) * 10), (10, 14, 20))
    for i, (name, im) in enumerate(faces):
        im.save(out_dir / f"{name}.png")
        c = i % cols
        r = i // cols
        sheet.paste(im, (10 + c * (W + 10), 10 + r * (H + 10)))
    sheet.save(out_dir / "watchfaces_preview_sheet.png")

    # Dedicated Nothing preview strip (3 variants)
    nothing_strip = Image.new("RGB", (W * 3 + 40, H + 20), (8, 10, 14))
    for i in range(3):
        nothing_strip.paste(faces[i][1], (10 + i * (W + 10), 10))
    nothing_strip.save(out_dir / "nothing_watchfaces_preview.png")
    print(f"Generated {len(faces)} custom watchfaces in {out_dir}")


if __name__ == "__main__":
    target = Path(__file__).resolve().parent.parent / "assets" / "watchfaces"
    generate_watchfaces(target)
