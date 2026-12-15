#!/usr/bin/env bash
set -euo pipefail

SDK_ROOT="${ANDROID_HOME:-/usr/local/android-sdk}"

if [ ! -x "${SDK_ROOT}/cmdline-tools/latest/bin/sdkmanager" ]; then
  sudo apt-get update -y
  sudo apt-get install -y unzip curl ca-certificates
  sudo mkdir -p "${SDK_ROOT}/cmdline-tools"
  TMP_ZIP="$(mktemp)"
  curl -fsSL "https://dl.android.google.com/android/repository/commandlinetools-linux-11076708_latest.zip" -o "${TMP_ZIP}"
  TMP_DIR="$(mktemp -d)"
  unzip -q "${TMP_ZIP}" -d "${TMP_DIR}"
  sudo rm -rf "${SDK_ROOT}/cmdline-tools/latest"
  sudo mv "${TMP_DIR}/cmdline-tools" "${SDK_ROOT}/cmdline-tools/latest"
  sudo chown -R "$(id -un):$(id -gn)" "${SDK_ROOT}"
  rm -rf "${TMP_ZIP}" "${TMP_DIR}"
fi

export PATH="${SDK_ROOT}/cmdline-tools/latest/bin:${SDK_ROOT}/platform-tools:${PATH}"
yes | sdkmanager --licenses >/dev/null || true
sdkmanager --install "platform-tools" "platforms;android-34" "build-tools;34.0.0"

if [ -f "package.json" ]; then
  npm install
fi

echo "Codespaces ready! Build Android APK with:"
echo "  cd android-native && gradle assembleDebug assembleRelease"
