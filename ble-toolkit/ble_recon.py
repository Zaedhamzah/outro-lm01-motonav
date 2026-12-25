#!/usr/bin/env python3
"""
BLE 5.4 Recon & Protocol Fingerprinter for Outro Smartwatch LM-01.
Requires: pip install bleak
Usage:
    python3 ble_recon.py scan
    python3 ble_recon.py dump <MAC_OR_UUID>
    python3 ble_recon.py probe <MAC_OR_UUID> <CHAR_UUID> <HEX_BYTES>
"""

import asyncio
import json
import sys
from pathlib import Path
from typing import Dict, List

FINGERPRINTS = [
    ("Da Fit / MoYoung (Realtek/GR5515/JL)", ["0000feea", "0000fee9"], "Tinggi (protokol notifikasi & watchface banyak terdokumentasi)"),
    ("Nordic UART Service (NUS)", ["6e400001-b5a3-f393-e0a9-e50e24dcca9e"], "Sangat Tinggi (TX/RX serial BLE terbuka)"),
    ("JieLi (JL AC695x / JL701x)", ["0000ae00", "0000ae30", "0000ae3a"], "Sedang (Notification Bridge paling stabil)"),
    ("GloryFit / VeryFit / RDFit", ["000001ff", "000055ff"], "Sedang (uji packet header 0xAB / 0x02)"),
    ("Huami / Zepp", ["0000fee0", "0000fee1"], "Tinggi (didukung Gadgetbridge)"),
    ("Generic BLE Watch (Bluetrum / AB / FitPro)", ["0000ff00", "0000ff12", "0000fff0"], "Rendah-Sedang (gunakan Notification Bridge + ASCII Aman)"),
    ("Apple ANCS", ["7905f431-b5ce-4e99-a40f-4b1e122d00d0"], "Gunakan Notification Bridge Android"),
]

WATCH_KEYWORDS = ("lm-01", "lm01", "outro", "watch", "smart", "colmi", "p8", "band", "fit")


def fingerprint_uuids(uuids: List[str]) -> Dict[str, str]:
    joined = " ".join(u.lower() for u in uuids)
    for family, needles, hackability in FINGERPRINTS:
        if any(n in joined for n in needles):
            return {"family": family, "hackability": hackability}
    return {
        "family": "Unknown / Proprietary",
        "hackability": "Gunakan Notification Bridge; simpan GATT dump untuk analisis packet.",
    }


def is_likely_watch(name: str) -> bool:
    low = (name or "").lower()
    return any(k in low for k in WATCH_KEYWORDS)


async def cmd_scan(timeout: float = 8.0) -> None:
    try:
        from bleak import BleakScanner
    except ImportError:
        print("Error: install dulu dengan -> pip install bleak")
        sys.exit(1)

    print(f"Scanning BLE devices selama {timeout:.0f} detik...")
    devices = await BleakScanner.discover(timeout=timeout, return_adv=True)
    rows = []
    for addr, (dev, adv) in devices.items():
        name = dev.name or adv.local_name or "(tanpa nama)"
        tag = "  <-- KEMUNGKINAN WATCH" if is_likely_watch(name) else ""
        rows.append((adv.rssi, addr, name, tag, list(adv.service_uuids or [])))

    for rssi, addr, name, tag, suuids in sorted(rows, reverse=True):
        print(f"  {addr}  RSSI={rssi:>4} dBm  {name}{tag}")
        if suuids:
            print(f"      adv_uuids: {', '.join(suuids)}")
    print(f"\nTotal: {len(rows)} perangkat ditemukan.")


async def cmd_dump(address: str, out_json: str = "lm01_gatt_dump.json") -> None:
    try:
        from bleak import BleakClient
    except ImportError:
        print("Error: install dulu dengan -> pip install bleak")
        sys.exit(1)

    print(f"Menghubungkan ke {address}...")
    async with BleakClient(address) as client:
        report = {"address": address, "services": []}
        all_uuids = []
        for svc in client.services:
            all_uuids.append(svc.uuid)
            svc_obj = {"uuid": svc.uuid, "description": svc.description, "characteristics": []}
            print(f"\n[SVC] {svc.uuid} ({svc.description})")
            for ch in svc.characteristics:
                props = ",".join(ch.properties)
                print(f"  ├─ {ch.uuid}  [{props}]")
                svc_obj["characteristics"].append({
                    "uuid": ch.uuid,
                    "handle": ch.handle,
                    "properties": ch.properties,
                })
            report["services"].append(svc_obj)

        fp = fingerprint_uuids(all_uuids)
        report["fingerprint"] = fp
        print(f"\n=== FINGERPRINT OUTRO LM-01 ===")
        print(f"Family     : {fp['family']}")
        print(f"Hackability: {fp['hackability']}")

        Path(out_json).write_text(json.dumps(report, indent=2), encoding="utf-8")
        print(f"\nDisimpan ke {out_json}")


async def cmd_probe(address: str, char_uuid: str, hex_payload: str) -> None:
    try:
        from bleak import BleakClient
    except ImportError:
        print("Error: install dulu dengan -> pip install bleak")
        sys.exit(1)

    data = bytes.fromhex(hex_payload.replace(" ", "").replace("0x", ""))
    print(f"WARNING: mengirim raw bytes ({len(data)}B) ke {char_uuid}: {data.hex()}")
    async with BleakClient(address) as client:
        await client.write_gatt_char(char_uuid, data, response=False)
        print("Terkirim! Cek apakah Outro LM-01 bergetar / layar menyala.")


def main() -> None:
    if len(sys.argv) < 2:
        print(__doc__.strip())
        sys.exit(1)
    cmd = sys.argv[1].lower()
    if cmd == "scan":
        asyncio.run(cmd_scan())
    elif cmd == "dump" and len(sys.argv) >= 3:
        asyncio.run(cmd_dump(sys.argv[2]))
    elif cmd == "probe" and len(sys.argv) >= 5:
        asyncio.run(cmd_probe(sys.argv[2], sys.argv[3], sys.argv[4]))
    else:
        print(__doc__.strip())
        sys.exit(1)


if __name__ == "__main__":
    main()
