"""Optional offline geometry check for StandClock.kt. Requires fontTools.

The drawing grid below mirrors the desk view. Keep both in sync when changing
stroke widths, side bearings or height limits. Android host tests are separate.
"""

import re
from pathlib import Path

from fontTools.pens.boundsPen import BoundsPen
from fontTools.svgLib.path import parse_path


source = Path(__file__).resolve().parents[1] / "app/src/main/java/com/aqua/clockwidgets/StandClock.kt"
paths = re.findall(r'"(M[^"]+)"', source.read_text(encoding="utf-8"))
assert len(paths) == 10
bounds = {}
for i, path in enumerate(paths):
    pen = BoundsPen(None)
    parse_path(path, pen)
    bounds[str(i)] = pen.bounds


def margin_for(stamp, tracking, link, radius):
    advance = (60 if link else 81) + tracking * 0.85
    trim = 14 if link else 17
    pad = 16 if link else 10
    width = (len(stamp) - 1) * advance + 37 - trim * stamp.count("1") + 2 * pad
    x = pad + (advance - 60) / 2
    margin = float("inf")
    for ch in stamp:
        if ch == ":":
            # Horizontal extent covers even the outer ring. Vertical positions
            # are 27 and 73 within the 100-unit cap height.
            margin = min(margin, x + 6, width - x - 30)
            x += 37
        else:
            left, top, right, bottom = bounds[ch]
            margin = min(
                margin,
                x + left - radius,
                width - x - right - radius,
                18 + top - radius,
                118 - bottom - radius,
            )
            x += advance - (trim if ch == "1" else 0)
    return margin


count = 0
# Echo draws a 1.7-unit stroke around a 10-unit expanded centerline.
for style, radius in [("Link", 10.5), ("Tower", 5.5), ("Echo", 5.85), ("Mist", 7.5)]:
    minimum = float("inf")
    for spacing in [-4, 0, 20]:
        for hour in range(24):
            for minute in range(60):
                for text in [f"{hour}:{minute:02}", f"{hour:02}:{minute:02}"]:
                    margin = margin_for(text, spacing, style == "Link", radius)
                    assert margin > 0, (style, text, spacing, margin)
                    minimum = min(minimum, margin)
                    count += 1
    print(f"{style} minimum margin {minimum:.3f} grid units")
print(f"{count} desk bounds checks passed")
