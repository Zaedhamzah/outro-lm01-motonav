import sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "ble-toolkit"))
import ble_recon
import nav_renderer


def test_fingerprints():
    assert "Da Fit" in ble_recon.fingerprint_uuids(["0000feea-0000-1000-8000-00805f9b34fb"])["family"]
    assert "Nordic UART" in ble_recon.fingerprint_uuids(["6e400001-b5a3-f393-e0a9-e50e24dcca9e"])["family"]
    assert "JieLi" in ble_recon.fingerprint_uuids(["0000ae00-0000-1000-8000-00805f9b34fb"])["family"]
    assert ble_recon.is_likely_watch("Outro LM-01") is True
    assert ble_recon.is_likely_watch("Living Room TV") is False


def test_hud_renderer_and_rgb565(tmp_path=None):
    out_dir = Path(__file__).resolve().parent.parent / "assets"
    nav_renderer.generate_all(out_dir)

    expected_bytes = 240 * 296 * 2
    for name in ("straight", "turn_left", "turn_right", "roundabout", "uturn", "arrived"):
        png_path = out_dir / f"hud_{name}_240x296.png"
        raw_path = out_dir / f"hud_{name}_240x296.rgb565"
        assert png_path.exists(), f"Missing {png_path}"
        assert raw_path.exists(), f"Missing {raw_path}"
        with Image.open(png_path) as im:
            assert im.size == (240, 296), f"Bad size {im.size}"
        assert raw_path.stat().st_size == expected_bytes, f"Bad rgb565 size for {name}"

    sheet = out_dir / "motonav_lm01_preview_sheet.png"
    assert sheet.exists()
    print("ALL PYTHON TOOLKIT TESTS PASSED!")


if __name__ == "__main__":
    test_fingerprints()
    test_hud_renderer_and_rgb565()
