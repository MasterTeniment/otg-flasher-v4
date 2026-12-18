#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK_ROOT="${ANDROID_HOME:-/usr/local/android-sdk}"
GRADLE_HOME="/usr/local/gradle-8.7"

if ! command -v unzip >/dev/null 2>&1 || ! command -v curl >/dev/null 2>&1; then
  sudo apt-get update -y
  sudo apt-get install -y unzip curl ca-certificates
fi

# Ensure Java 17 is active (AGP 8.5.2 fails on Java 25/27)
CURRENT_JAVA_VER="$(java -version 2>&1 | head -n 1 | sed -E 's/.*"([0-9]+).*/\1/' || true)"
if [ "${CURRENT_JAVA_VER}" != "17" ]; then
  if [ -d "/usr/lib/jvm/java-17-openjdk-amd64" ]; then
    export JAVA_HOME="/usr/lib/jvm/java-17-openjdk-amd64"
  else
    sudo apt-get update -y
    sudo apt-get install -y openjdk-17-jdk
    export JAVA_HOME="/usr/lib/jvm/java-17-openjdk-amd64"
  fi
elif [ -z "${JAVA_HOME:-}" ]; then
  export JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")"
fi

# Ensure Gradle 8.7 is installed (Codespaces universal image ships Gradle 9.x)
if ! gradle --version 2>/dev/null | grep -q "Gradle 8.7"; then
  if [ ! -x "${GRADLE_HOME}/bin/gradle" ]; then
    TMP_GRADLE="$(mktemp)"
    curl -fsSL "https://services.gradle.org/distributions/gradle-8.7-bin.zip" -o "${TMP_GRADLE}"
    sudo mkdir -p /usr/local
    sudo rm -rf "${GRADLE_HOME}"
    sudo unzip -q "${TMP_GRADLE}" -d /usr/local
    rm -f "${TMP_GRADLE}"
  fi
  GRADLE_BIN_DIR="${GRADLE_HOME}/bin"
else
  GRADLE_BIN_DIR="$(dirname "$(command -v gradle)")"
fi

# Install Android SDK Command-Line Tools 34 if missing
if [ ! -x "${SDK_ROOT}/cmdline-tools/latest/bin/sdkmanager" ]; then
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

export ANDROID_HOME="${SDK_ROOT}"
export ANDROID_SDK_ROOT="${SDK_ROOT}"
export PATH="${GRADLE_BIN_DIR}:${JAVA_HOME}/bin:${SDK_ROOT}/cmdline-tools/latest/bin:${SDK_ROOT}/platform-tools:${PATH}"

yes | sdkmanager --licenses >/dev/null || true
sdkmanager --install "platform-tools" "platforms;android-34" "build-tools;34.0.0"

# Persist environment variables for future terminals (even without container rebuild)
for RC_FILE in "${HOME}/.bashrc" "${HOME}/.zshrc"; do
  if [ -f "${RC_FILE}" ] && ! grep -q "OTG_FLASHTOOL_ENV" "${RC_FILE}"; then
    cat >> "${RC_FILE}" <<EOF

# OTG_FLASHTOOL_ENV
export JAVA_HOME="${JAVA_HOME}"
export ANDROID_HOME="${SDK_ROOT}"
export ANDROID_SDK_ROOT="${SDK_ROOT}"
export PATH="${GRADLE_BIN_DIR}:\${JAVA_HOME}/bin:\${ANDROID_HOME}/cmdline-tools/latest/bin:\${ANDROID_HOME}/platform-tools:\${PATH}"
EOF
  fi
done

# Write android-native/local.properties (gitignored) so Gradle always finds Android SDK
if [ -d "${REPO_ROOT}/android-native" ]; then
  printf "sdk.dir=%s\n" "${SDK_ROOT}" > "${REPO_ROOT}/android-native/local.properties"
fi

if [ -f "${REPO_ROOT}/package.json" ] && [ ! -d "${REPO_ROOT}/node_modules" ]; then
  (cd "${REPO_ROOT}" && npm install)
fi

echo "Codespaces ready! Run:"
echo "  cd ${REPO_ROOT}/android-native && gradle assembleDebug assembleRelease"
