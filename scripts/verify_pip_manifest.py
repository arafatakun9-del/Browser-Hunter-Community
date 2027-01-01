#!/usr/bin/env python3
"""Validate manifest declarations that are not exposed through public SDK APIs."""
import xml.etree.ElementTree as ET

ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
manifest = ET.parse("app/src/main/AndroidManifest.xml").getroot()
activity = next(
    (node for node in manifest.findall("./application/activity")
     if node.get(ANDROID_NS + "name") == ".MainActivity"),
    None,
)
if activity is None:
    raise SystemExit("FAIL: MainActivity declaration is missing")
if activity.get(ANDROID_NS + "supportsPictureInPicture") != "true":
    raise SystemExit("FAIL: MainActivity must declare android:supportsPictureInPicture=\"true\"")
print("PASS: MainActivity declares Picture-in-Picture support.")
