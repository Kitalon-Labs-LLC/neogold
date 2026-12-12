"""Generate ArUco scan-sample photos for trying a screening from the phone gallery.

The app reads the printed card with OpenCV ArUco (DICT_4X4_50, ADR-018). The golden vision images in
testdata/golden/vision use AprilTag markers, so the app rejects them with "Card not found". These samples use the
ArUco artwork of the printed card and a skin window with a known colour, so each photo passes the quality gate.

Output: testdata/scan-samples/
  scan_01_normal_aruco.png
  scan_02_jaundice_aruco.png
  scan_03_jaundice_dark_skin_aruco.png
  scan_04_jaundice_aruco_tilt10.png
  scan_05_high_jaundice_aruco.png
  manifest.json

Run from the repository root: python tools/generate_scan_samples.py

The skin window colours are synthetic test values, not clinical measurements. Real newborn data never goes here.
"""

import hashlib
import json
import sys
from pathlib import Path

import cv2

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_vision_testdata import load_spec, render_camera_frame, render_canonical_card

OUT_DIR = Path("testdata/scan-samples")

SAMPLES = [
    {
        "filename": "scan_01_normal_aruco.png",
        "description": "Normal newborn skin (L*=62, a*=14, b*=20), ArUco card, face-on",
        "lab": (62.0, 14.0, 20.0),
        "tilt_deg": 0.0,
    },
    {
        "filename": "scan_02_jaundice_aruco.png",
        "description": "Jaundiced skin (L*=66, a*=10, b*=32), ArUco card, face-on",
        "lab": (66.0, 10.0, 32.0),
        "tilt_deg": 0.0,
    },
    {
        "filename": "scan_03_jaundice_dark_skin_aruco.png",
        "description": "Dark skin with high yellowness (L*=40, a*=6, b*=27), ArUco card, face-on",
        "lab": (40.0, 6.0, 27.0),
        "tilt_deg": 0.0,
    },
    {
        "filename": "scan_04_jaundice_aruco_tilt10.png",
        "description": "Jaundiced skin, ArUco card, 10 degree tilt (inside the 20 degree limit)",
        "lab": (66.0, 10.0, 32.0),
        "tilt_deg": 10.0,
    },
    {
        "filename": "scan_05_high_jaundice_aruco.png",
        "description": "High jaundice in skin (L*=64, a*=8, b*=44), ArUco card, face-on",
        "lab": (64.0, 8.0, 44.0),
        "tilt_deg": 0.0,
    },
]


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()


def detect_marker_ids(image, dictionary):
    detector = cv2.aruco.ArucoDetector(dictionary, cv2.aruco.DetectorParameters())
    _, ids, _ = detector.detectMarkers(image)
    return [] if ids is None else sorted(int(i) for i in ids.flatten())


def main():
    spec = load_spec()
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    dictionary = cv2.aruco.getPredefinedDictionary(cv2.aruco.DICT_4X4_50)

    manifest = {"dataset": "scan_samples", "count": len(SAMPLES), "images": []}
    for sample in SAMPLES:
        card = render_canonical_card(
            spec,
            marker_family="ARUCO_4X4",
            window_lab=sample["lab"],
        )
        frame = render_camera_frame(card, tilt_deg=sample["tilt_deg"])
        path = OUT_DIR / sample["filename"]
        cv2.imwrite(str(path), frame)

        ids = detect_marker_ids(frame, dictionary)
        if ids != [0, 1, 2, 3]:
            raise SystemExit(f"{sample['filename']}: OpenCV found marker IDs {ids}, expected [0, 1, 2, 3]")

        sha = sha256(path)
        manifest["images"].append(
            {
                "filename": sample["filename"],
                "description": sample["description"],
                "window_lab": list(sample["lab"]),
                "tilt_deg": sample["tilt_deg"],
                "marker_ids": ids,
                "sha256": sha,
            }
        )
        print(f"Generated {sample['filename']}: markers {ids}")

    with open(OUT_DIR / "manifest.json", "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=2)
        f.write("\n")

    print(f"Scan samples generated in {OUT_DIR} ({len(SAMPLES)} images)")


if __name__ == "__main__":
    main()
