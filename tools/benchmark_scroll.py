#!/usr/bin/env python3
"""Collect comparable Explore scroll samples on an already prepared Android device.

Use a release-like, locally test-signed APK, open Explore at the same scroll
position, keep screen/refresh-rate/thermal conditions constant, and give each
build a different --label and --out directory. Do not compare debug/emulator
samples directly with physical release samples.
"""
import argparse
import json
import re
import subprocess
import time
from pathlib import Path

PACKAGE = "com.aqua.clockwidgets"


def metric(text, label):
    match = re.search(r"^\s*" + re.escape(label) + r":\s*([^\r\n]+)", text, re.M)
    return match.group(1).strip() if match else None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True, help="adb device serial")
    parser.add_argument("--label", required=True, help="e.g. baseline-release")
    parser.add_argument("--out", required=True, type=Path, help="new output directory")
    parser.add_argument("--runs", type=int, default=5)
    parser.add_argument("--swipes", type=int, default=5)
    parser.add_argument("--duration-ms", type=int, default=420)
    parser.add_argument("--pause-ms", type=int, default=300)
    args = parser.parse_args()
    if not (1 <= args.runs <= 20 and 1 <= args.swipes <= 30 and
            50 <= args.duration_ms <= 2000 and 0 <= args.pause_ms <= 3000):
        parser.error("run, swipe or timing values out of bounds")

    def adb(*command):
        return subprocess.run(
            ["adb", "-s", args.serial, *command], check=True, text=True,
            stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=30,
        ).stdout

    # Verify install and foreground state before collecting data.
    if not adb("shell", "pm", "path", PACKAGE).strip():
        parser.error("Aqua Clock Widgets is not installed")
    resumed = adb("shell", "dumpsys", "activity", "activities")
    if not any(PACKAGE in line for line in resumed.splitlines()
               if "ResumedActivity" in line or "topResumedActivity" in line):
        parser.error("Open Aqua Clock Widgets and navigate to Explore first")
    size = adb("shell", "wm", "size")
    dimensions = re.findall(r"(\d+)x(\d+)", size)
    if not dimensions:
        parser.error("Unable to determine display size")
    width, height = map(int, dimensions[-1])
    if width >= height:
        parser.error("Use portrait orientation for comparable runs")

    args.out.mkdir(parents=True, exist_ok=False)
    metadata = {
        "label": args.label,
        "instructions": "Must manually confirm identical Explore/scroll position, build type and device state.",
        "model": adb("shell", "getprop", "ro.product.model").strip(),
        "api": adb("shell", "getprop", "ro.build.version.sdk").strip(),
        "fingerprint": adb("shell", "getprop", "ro.build.fingerprint").strip(),
        "display_size": size.strip(),
        "density": adb("shell", "wm", "density").strip(),
        "runs": args.runs,
        "swipes": args.swipes,
        "duration_ms": args.duration_ms,
        "pause_ms": args.pause_ms,
        "samples": [],
    }
    (args.out / "metadata.json").write_text(json.dumps(metadata, indent=2))
    x, low, high = round(width * .58), round(height * .73), round(height * .30)

    for run in range(args.runs):
        # Begin each measured downward/upward sequence at the same approximate
        # scroll position by returning to the top, outside the measurement.
        for _ in range(12):
            adb("shell", "input", "swipe", str(x), str(high), str(x), str(low), "160")
        time.sleep(1)
        adb("shell", "dumpsys", "gfxinfo", PACKAGE, "reset")
        for _ in range(args.swipes):
            adb("shell", "input", "swipe", str(x), str(low), str(x), str(high),
                str(args.duration_ms))
            time.sleep(args.pause_ms / 1000)
        gfx = adb("shell", "dumpsys", "gfxinfo", PACKAGE)
        memory = adb("shell", "dumpsys", "meminfo", PACKAGE)
        (args.out / f"run-{run + 1}-gfxinfo.txt").write_text(gfx)
        (args.out / f"run-{run + 1}-meminfo.txt").write_text(memory)
        metadata["samples"].append({
            "run": run + 1,
            **{field: metric(gfx, field) for field in (
                "Total frames rendered", "Janky frames", "50th percentile",
                "90th percentile", "95th percentile", "99th percentile",
            )},
        })
        (args.out / "metadata.json").write_text(json.dumps(metadata, indent=2))
    print(f"Saved {args.runs} samples in {args.out}; inspect raw logs and metadata.")


if __name__ == "__main__":
    main()
