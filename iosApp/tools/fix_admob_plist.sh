#!/bin/sh
# AdMob 10 es estático y su framework llega sin Info.plist. Xcode 27 lo mete en la app y no puede firmarlo.
# Se le pone la ficha que falta en los paquetes descargados. Uso: fix_admob_plist.sh <carpeta DerivedData del proyecto>
for F in "$1"/SourcePackages/artifacts/swift-package-manager-google-mobile-ads/GoogleMobileAds/GoogleMobileAds.xcframework/*/GoogleMobileAds.framework; do
  [ -d "$F" ] && [ ! -f "$F/Info.plist" ] || continue
  cat > "$F/Info.plist" <<'PLIST'
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
<key>CFBundleExecutable</key><string>GoogleMobileAds</string>
<key>CFBundleIdentifier</key><string>com.google.GoogleMobileAds</string>
<key>CFBundleName</key><string>GoogleMobileAds</string>
<key>CFBundlePackageType</key><string>FMWK</string>
<key>CFBundleShortVersionString</key><string>10.14.0</string>
<key>CFBundleVersion</key><string>10.14.0</string>
<key>MinimumOSVersion</key><string>15.0</string>
</dict>
</plist>
PLIST
done
