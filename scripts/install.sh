#!/usr/bin/env bash
# Compila o release assinado com a chave permanente e instala por cima no celular.
set -euo pipefail
cd "$(dirname "$0")/.."
export ANDROID_HOME="${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}"
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
export KEYSTORE_FILE="$HOME/.kana-signing/kana-gate.jks"
export KEYSTORE_PASSWORD="$(cat "$HOME/.kana-signing/kana-gate-password.txt")"
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
