#!/bin/bash
set -e
SDK="${SDK:-$HOME/.android-sdk-dsh}"
mkdir -p "$SDK"
cd "$SDK"

if [ ! -f "$SDK/platforms/android-28/android.jar" ]; then
  echo "== platform 28"
  curl -sL -o platform28.zip https://dl.google.com/android/repository/platform-28_r06.zip
  unzip -q -o platform28.zip -d platform-tmp
  mkdir -p platforms
  rm -rf platforms/android-28
  mv platform-tmp/android-9 platforms/android-28
  rm -rf platform-tmp platform28.zip
fi

if [ ! -x "$SDK/build-tools/36.0.0/aapt2" ]; then
  echo "== build-tools 36"
  curl -sL -o bt36.zip https://dl.google.com/android/repository/build-tools_r36_macosx.zip
  unzip -q -o bt36.zip -d bt-tmp
  mkdir -p build-tools
  rm -rf build-tools/36.0.0
  mv bt-tmp/android-16 build-tools/36.0.0
  rm -rf bt-tmp bt36.zip
fi

echo "SDK ready: $SDK"
