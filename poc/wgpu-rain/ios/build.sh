#!/bin/sh
# 사용: build.sh <rust|baseline> <sim|device>  → ios/build/<variant>-<dest>/RainPoc.app
set -e
cd "$(dirname "$0")/.."
export PATH="$HOME/.cargo/bin:$PATH"
variant=$1; dest=$2
case $dest in
  sim) triple=aarch64-apple-ios-sim; swift_target=arm64-apple-ios17.0-simulator; sdk=iphonesimulator ;;
  device) triple=aarch64-apple-ios; swift_target=arm64-apple-ios17.0; sdk=iphoneos ;;
esac
out=ios/build/$variant-$dest/RainPoc.app
rm -rf "$out"; mkdir -p "$out"
flags="-O -parse-as-library -target $swift_target -sdk $(xcrun --sdk $sdk --show-sdk-path) -Xlinker -dead_strip"
if [ "$variant" = rust ]; then
  cargo build --release --target $triple --no-default-features
  lib=target/$triple/release
  swiftc $flags -import-objc-header ios/bridge.h ios/main.swift -o "$out/RainPoc" \
    $lib/libwgpu_rain.a -framework Metal -framework QuartzCore -framework CoreGraphics -framework Foundation -liconv -lobjc
else
  swiftc $flags -D NORUST ios/main.swift -o "$out/RainPoc"
fi
strip -x "$out/RainPoc"
cat > "$out/Info.plist" <<PL
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
<key>CFBundleIdentifier</key><string>com.kintmin.RainPoc</string>
<key>CFBundleExecutable</key><string>RainPoc</string>
<key>CFBundleName</key><string>RainPoc</string>
<key>CFBundlePackageType</key><string>APPL</string>
<key>CFBundleVersion</key><string>1</string>
<key>CFBundleShortVersionString</key><string>1.0</string>
<key>UILaunchScreen</key><dict/>
<key>MinimumOSVersion</key><string>17.0</string>
</dict></plist>
PL
