#!/usr/bin/env python3
"""Fast source-level guardrails. Does not replace Android lint, build, or tests."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app/src/main/res"
ANDROID = "{http://schemas.android.com/apk/res/android}"


def main():
    failures = []
    for xml in (ROOT / "app/src/main").rglob("*.xml"):
        try:
            ET.parse(xml)
        except ET.ParseError as error:
            failures.append(f"{xml.relative_to(ROOT)}: {error}")
    en = ET.parse(RES / "values/strings.xml").getroot()
    vi = ET.parse(RES / "values-vi/strings.xml").getroot()

    def names(root):
        return [(node.tag, node.attrib["name"]) for node in root]

    if set(names(en)) != set(names(vi)):
        failures.append("EN/VI resource names differ")
    for root in (en, vi):
        if len(names(root)) != len(set(names(root))):
            failures.append("Duplicate translated resource names")

    manifest = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot()
    permissions = {p.get(ANDROID + "name") for p in manifest
                   if p.tag.startswith("uses-permission")}
    if permissions != {"android.permission.RECEIVE_BOOT_COMPLETED","android.permission.INTERNET","android.permission.ACCESS_COARSE_LOCATION"}:
        failures.append(f"Unexpected source manifest permissions: {permissions}")

    app = manifest.find("application")
    for tag, name in [
        ("receiver", ".ClockProvider"),
        ("receiver", ".PinReceiver"),
        ("activity", ".ExternalActionActivity"),
    ]:
        matches = [node for node in app.findall(tag)
                   if node.get(ANDROID + "name") == name]
        if len(matches) != 1 or matches[0].get(ANDROID + "exported") != "false":
            failures.append(f"{name} must remain private")
    if ET.parse(RES / "xml/clock_widget.xml").getroot().get(
        ANDROID + "updatePeriodMillis"
    ) != "0":
        failures.append("Periodic widget updates must remain disabled")
    if failures:
        print("\n".join(failures), file=sys.stderr)
        return 1
    print("PASS: source XML, EN/VI resource parity, permissions, private components, no periodic widget updates.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
