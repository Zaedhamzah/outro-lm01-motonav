#!/usr/bin/env python3
"""
High-Contrast 240x296 Turn-by-Turn HUD Asset Generator for Outro Smartwatch LM-01.
Produces:
  - Individual 240x296 PNG cards matching the exact Outro LM-01 2.01" TFT resolution
  - RGB565 raw binary frames (.rgb565) ready for custom watchface/BLE image-push hacks
  - A preview sprite sheet summarizing all maneuver icons
"""

from pathlib import Path
from typing import Tuple
from PIL import Image, ImageDraw, ImageFont

# Exact Outro LM-01 resolution from official listing specs
WATCH_W = 240
WATCH_H = 296

BG = (3, 7, 18)
GREEN = (34, 229, 139)
AMBER = (255, 176, 32)
CYAN = (56, 189, 248)
TEXT_MAIN = (248, 250, 252)
TEXT_MUTED = (148, 163, 184)
PANEL = (15, 23, 42)


def load_font(size: int, bold: bool = True) -> ImageFont.ImageFont:
    candidates = [
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    ]
    for path in candidates:
        if Path(path).exists():
            return ImageFont.truetype(path, size=size)
    return ImageFont.load_default()


def draw_maneuver_arrow(draw: ImageDraw.ImageDraw, maneuver: str, cx: int, cy: int, color: Tuple[int, int, int]) -> None:
    stroke = 18
    if maneuver == "straight":
        draw.line([(cx, cy + 56), (cx, cy - 36)], fill=color, width=stroke)
        draw.polygon([(cx, cy - 66), (cx - 34, cy - 18), (cx + 34, cy - 18)], fill=color)
    elif maneuver == "turn_left":
        draw.line([(cx + 32, cy + 56), (cx + 32, cy - 8), (cx - 24, cy - 8)], fill=color, width=stroke, joint="curve")
        draw.polygon([(cx - 56, cy - 8), (cx - 10, cy - 42), (cx - 10, cy + 26)], fill=color)
    elif maneuver == "turn_right":
        draw.line([(cx - 32, cy + 56), (cx - 32, cy - 8), (cx + 24, cy - 8)], fill=color, width=stroke, joint="curve")
        draw.polygon([(cx + 56, cy - 8), (cx + 10, cy - 42), (cx + 10, cy + 26)], fill=color)
    elif maneuver == "uturn":
        draw.arc([cx - 34, cy - 52, cx + 34, cy + 16], start=180, end=360, fill=color, width=stroke)
        draw.line([(cx + 26, cy - 18), (cx + 26, cy + 52)], fill=color, width=stroke)
        draw.line([(cx - 26, cy - 18), (cx - 26, cy + 18)], fill=color, width=stroke)
        draw.polygon([(cx - 26, cy + 52), (cx - 54, cy + 10), (cx + 2, cy + 10)], fill=color)
    elif maneuver == "roundabout":
        # Subtle grey unused exits (left & top) so the ring reads immediately as a roundabout
        muted_ring = (71, 85, 105)
        draw.line([(cx - 52, cy - 2), (cx - 28, cy - 2)], fill=muted_ring, width=10)
        draw.line([(cx, cy - 54), (cx, cy - 30)], fill=muted_ring, width=10)
        # Main roundabout ring + active bottom entry -> counter-clockwise -> exit right-up
        draw.ellipse([cx - 32, cy - 32, cx + 32, cy + 32], outline=muted_ring, width=12)
        draw.arc([cx - 32, cy - 32, cx + 32, cy + 32], start=0, end=90, fill=color, width=12)
        draw.line([(cx, cy + 62), (cx, cy + 28)], fill=color, width=14)
        draw.line([(cx + 28, cy - 2), (cx + 56, cy - 2)], fill=color, width=14)
        draw.polygon([(cx + 72, cy - 2), (cx + 42, cy - 26), (cx + 42, cy + 22)], fill=color)
    elif maneuver == "arrived":
        draw.ellipse([cx - 46, cy - 46, cx + 46, cy + 46], outline=color, width=10)
        draw.line([(cx - 22, cy + 2), (cx - 4, cy + 22), (cx + 26, cy - 18)], fill=color, width=14, joint="curve")


def image_to_rgb565_bytes(img: Image.Image) -> bytes:
    """Convert RGB PIL image into big-endian RGB565 raw bytes for embedded TFT screens."""
    rgb = img.convert("RGB")
    out = bytearray(rgb.width * rgb.height * 2)
    idx = 0
    for r, g, b in rgb.getdata():
        val = ((r & 0xF8) << 8) | ((g & 0xFC) << 3) | (b >> 3)
        out[idx] = (val >> 8) & 0xFF
        out[idx + 1] = val & 0xFF
        idx += 2
    return bytes(out)


def render_hud_card(maneuver: str, distance: str, street: str, eta: str, urgent: bool = False) -> Image.Image:
    img = Image.new("RGB", (WATCH_W, WATCH_H), BG)
    draw = ImageDraw.Draw(img)

    accent = AMBER if urgent else (CYAN if maneuver == "roundabout" else GREEN)

    # Top status bar
    draw.rectangle([0, 0, WATCH_W, 34], fill=PANEL)
    f_top = load_font(13, bold=True)
    draw.text((14, 9), "MOTONAV LM-01", fill=TEXT_MUTED, font=f_top)
    draw.text((WATCH_W - 54, 9), "14:20", fill=TEXT_MAIN, font=f_top)

    # Subtle accent ring/border on urgent turn
    if urgent:
        draw.rounded_rectangle([4, 38, WATCH_W - 4, WATCH_H - 4], radius=18, outline=AMBER, width=3)

    # Giant maneuver arrow
    draw_maneuver_arrow(draw, maneuver, WATCH_W // 2, 108, accent)

    # Giant distance
    f_dist = load_font(44, bold=True)
    bbox = draw.textbbox((0, 0), distance, font=f_dist)
    dw = bbox[2] - bbox[0]
    draw.text(((WATCH_W - dw) // 2, 180), distance, fill=TEXT_MAIN, font=f_dist)

    # Street name
    f_street = load_font(17, bold=True)
    short_street = street if len(street) <= 22 else street[:20] + "…"
    sb = draw.textbbox((0, 0), short_street, font=f_street)
    sw = sb[2] - sb[0]
    draw.text(((WATCH_W - sw) // 2, 232), short_street, fill=accent, font=f_street)

    # Footer ETA
    f_eta = load_font(14, bold=False)
    eb = draw.textbbox((0, 0), eta, font=f_eta)
    ew = eb[2] - eb[0]
    draw.text(((WATCH_W - ew) // 2, 260), eta, fill=TEXT_MUTED, font=f_eta)
    return img


def generate_all(out_dir: Path) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    cards = [
        ("straight", "650 m", "Jl. M.H. Thamrin", "ETA 14:32 · 5.2 km", False),
        ("turn_left", "150 m", "Jl. Kebon Sirih", "ETA 14:32 · 4.5 km", False),
        ("turn_right", "40 m", "Jl. Sudirman", "SIAP BELOK!", True),
        ("roundabout", "200 m", "Bundaran HI", "Keluar ke-2", False),
        ("uturn", "100 m", "Jl. Gatot Subroto", "PUTAR BALIK", True),
        ("arrived", "0 m", "Plaza Senayan", "Sampai di tujuan", False),
    ]

    sheet = Image.new("RGB", (WATCH_W * 3 + 40, WATCH_H * 2 + 30), (10, 14, 20))
    for i, (man, dist, street, eta, urgent) in enumerate(cards):
        img = render_hud_card(man, dist, street, eta, urgent)
        img.save(out_dir / f"hud_{man}_240x296.png")
        raw = image_to_rgb565_bytes(img)
        (out_dir / f"hud_{man}_240x296.rgb565").write_bytes(raw)

        col = i % 3
        row = i // 3
        sheet.paste(img, (10 + col * (WATCH_W + 10), 10 + row * (WATCH_H + 10)))

    sheet.save(out_dir / "motonav_lm01_preview_sheet.png")
    print(f"Generated {len(cards)} HUD cards (PNG + RGB565) in {out_dir}")


if __name__ == "__main__":
    target = Path(__file__).resolve().parent.parent / "assets"
    generate_all(target)
