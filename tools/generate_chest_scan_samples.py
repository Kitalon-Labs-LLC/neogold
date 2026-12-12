"""Generate scan-sample photos of the card lying on a (synthetic) baby chest or forehead.

The plain samples in testdata/scan-samples/ are the card on a white sheet. For a demo on a phone, or for a
reader who has no baby at hand, these show the same card on a chest or forehead photo so the picture looks
like a real screening photo. The backgrounds are AI-made synthetic pictures (no real patient). The card, its
markers and its skin window are rendered from card/spec/card-v1.json, so the app reads them exactly like a
printed card.

Output: testdata/scan-samples/chest_*.png, forehead_*.png, and the matching manifest entries.

Run from the repository root: python tools/generate_chest_scan_samples.py
"""

import hashlib
import json
import math
import sys
from pathlib import Path

import cv2
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_vision_testdata import load_spec, render_canonical_card

OUT_DIR = Path("testdata/scan-samples")
FRAME_W, FRAME_H = 1600, 1200

BACKGROUNDS = {
    # A drawn asset the app also shows on the "Prepare for photo" page.
    "chest": Path("android/core/designsystem/src/main/res/drawable-nodpi/chest_guide.jpg"),
    "forehead": Path("testdata/scan-samples/source/forehead_background.jpg"),
}

# filename, description, skin colour (CIE Lab), tilt in degrees, background, card scale, card centre
SAMPLES = [
    ("chest_01_normal_aruco.png", "Card on a chest, normal skin (L*=62, a*=14, b*=20)", (62.0, 14.0, 20.0), 6.0, "chest", 0.62, (800, 600)),
    ("chest_02_jaundice_aruco.png", "Card on a chest, jaundiced skin (L*=66, a*=10, b*=32)", (66.0, 10.0, 32.0), 6.0, "chest", 0.62, (800, 600)),
    ("chest_03_high_jaundice_aruco.png", "Card on a chest, strong jaundice (L*=64, a*=8, b*=44)", (64.0, 8.0, 44.0), 6.0, "chest", 0.62, (800, 600)),
    ("chest_04_dark_skin_aruco.png", "Card on a chest, dark skin with yellowness (L*=40, a*=6, b*=27)", (40.0, 6.0, 27.0), 6.0, "chest", 0.62, (800, 600)),
    ("forehead_01_normal_aruco.png", "Card on a forehead, normal skin (L*=62, a*=14, b*=20)", (62.0, 14.0, 20.0), 4.0, "forehead", 0.52, (800, 620)),
    ("forehead_02_jaundice_aruco.png", "Card on a forehead, jaundiced skin (L*=66, a*=10, b*=32)", (66.0, 10.0, 32.0), 4.0, "forehead", 0.52, (800, 620)),
    ("forehead_03_high_jaundice_aruco.png", "Card on a forehead, strong jaundice (L*=64, a*=8, b*=44)", (64.0, 8.0, 44.0), 4.0, "forehead", 0.52, (800, 620)),
]


def load_background(name: str) -> np.ndarray:
    """The background photo, cropped to the sample frame."""
    path = BACKGROUNDS[name]
    image = cv2.imread(str(path), cv2.IMREAD_COLOR)
    if image is None:
        raise SystemExit(f"Background photo not found: {path}")
    return cv2.resize(image, (FRAME_W, FRAME_H), interpolation=cv2.INTER_AREA)


def tint_skin(frame: np.ndarray, lab, strength: float) -> np.ndarray:
    """Move the skin part of the way to the sample's skin colour, so the skin window matches the skin."""
    skin = cv2.cvtColor(frame, cv2.COLOR_BGR2LAB).astype(np.float32)
    target = np.array([lab[0] * 255.0 / 100.0, lab[1] + 128.0, lab[2] + 128.0], dtype=np.float32)
    blended = np.clip(skin * (1.0 - strength) + target * strength, 0, 255)
    # The white cloth and the pale hair are close to a*=128; the skin is redder.
    warm = skin[..., 1]
    mask = np.clip((warm - 131.0) / 4.0, 0.0, 1.0)
    mask = cv2.GaussianBlur(mask, (31, 31), 0)[..., None]
    out = skin * (1.0 - mask) + blended * mask
    return cv2.cvtColor(np.clip(out, 0, 255).astype(np.uint8), cv2.COLOR_LAB2BGR)


def warped_card(card: np.ndarray, scale: float, tilt_deg: float, center) -> tuple:
    """Warp the card as if it lay flat on the skin, seen from above with a small tilt."""
    ch, cw = card.shape[0], card.shape[1]
    corners = np.array([
        [-cw / 2, -ch / 2, 0],
        [cw / 2, -ch / 2, 0],
        [cw / 2, ch / 2, 0],
        [-cw / 2, ch / 2, 0],
    ], dtype=np.float32) * scale

    rad = math.radians(tilt_deg)
    cos_t, sin_t = math.cos(rad), math.sin(rad)
    rot_x = np.array([[1, 0, 0], [0, cos_t, -sin_t], [0, sin_t, cos_t]], dtype=np.float32)
    corners = corners @ rot_x.T

    focal = 2200.0
    pts_dst = []
    for pt in corners:
        z = pt[2] + focal
        pts_dst.append([(pt[0] * focal) / z + center[0], (pt[1] * focal) / z + center[1]])
    pts_dst = np.array(pts_dst, dtype=np.float32)

    pts_src = np.array([[0, 0], [cw, 0], [cw, ch], [0, ch]], dtype=np.float32)
    matrix = cv2.getPerspectiveTransform(pts_src, pts_dst)
    warped = cv2.warpPerspective(card, matrix, (FRAME_W, FRAME_H), flags=cv2.INTER_LINEAR)
    mask = cv2.warpPerspective(
        np.ones((ch, cw), dtype=np.uint8) * 255, matrix, (FRAME_W, FRAME_H), flags=cv2.INTER_LINEAR
    )
    return warped, mask


def compose(frame: np.ndarray, card: np.ndarray, scale: float, tilt_deg: float, center) -> np.ndarray:
    warped, mask = warped_card(card, scale=scale, tilt_deg=tilt_deg, center=center)

    # A soft shadow under the card, so it does not look pasted on.
    dx, dy = 14, 18
    shadow_mask = np.zeros_like(mask)
    shadow_mask[dy:, dx:] = mask[: FRAME_H - dy, : FRAME_W - dx]
    shadow_mask = cv2.GaussianBlur(shadow_mask, (61, 61), 0).astype(np.float32) / 255.0
    frame = (frame.astype(np.float32) * (1.0 - 0.35 * shadow_mask)[..., None]).astype(np.uint8)

    alpha = (mask.astype(np.float32) / 255.0)[..., None]
    out = frame.astype(np.float32) * (1.0 - alpha) + warped.astype(np.float32) * alpha
    return np.clip(out, 0, 255).astype(np.uint8)


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        while chunk := handle.read(65536):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> None:
    spec = load_spec()
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    backgrounds = {name: load_background(name) for name in BACKGROUNDS}
    dictionary = cv2.aruco.getPredefinedDictionary(cv2.aruco.DICT_4X4_50)
    detector = cv2.aruco.ArucoDetector(dictionary, cv2.aruco.DetectorParameters())

    entries = []
    for filename, description, lab, tilt, background, scale, center in SAMPLES:
        card = render_canonical_card(spec, marker_family="ARUCO_4X4", window_lab=lab)
        frame = compose(tint_skin(backgrounds[background], lab, strength=0.55), card, scale, tilt, center)
        path = OUT_DIR / filename
        cv2.imwrite(str(path), frame, [cv2.IMWRITE_PNG_COMPRESSION, 9])

        _, ids, _ = detector.detectMarkers(frame)
        found = [] if ids is None else sorted(int(i) for i in ids.flatten())
        if found != [0, 1, 2, 3]:
            raise SystemExit(f"{filename}: OpenCV found marker IDs {found}, expected [0, 1, 2, 3]")
        print(f"Generated {filename}: markers {found} ({description})")
        entries.append({
            "filename": filename,
            "description": description,
            "window_lab": list(lab),
            "tilt_deg": tilt,
            "background": f"synthetic {background} photo",
            "marker_ids": found,
            "sha256": sha256(path),
        })

    manifest_path = OUT_DIR / "manifest.json"
    manifest = json.loads(manifest_path.read_text(encoding="utf-8")) if manifest_path.exists() else {"images": []}
    names = {entry["filename"] for entry in entries}
    manifest["images"] = [img for img in manifest["images"] if img["filename"] not in names] + entries
    manifest["count"] = len(manifest["images"])
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")

    print(f"Samples generated in {OUT_DIR} ({len(SAMPLES)} images, manifest updated)")


if __name__ == "__main__":
    main()
