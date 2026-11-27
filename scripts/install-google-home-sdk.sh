#!/usr/bin/env bash
# Copia o conteúdo «com/» de um ZIP das Home APIs para third_party/home-sdk-maven/
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/third_party/home-sdk-maven"
ZIP="${1:?Uso: ./scripts/install-google-home-sdk.sh caminho/para/home.android.sdk_*.zip}"

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
unzip -q "$ZIP" -d "$TMP"
SRC="$(find "$TMP" -type d -name com | head -n 1)"
if [[ -z "$SRC" ]]; then
  echo "Não encontrei a pasta com/ no ZIP." >&2
  exit 1
fi
mkdir -p "$DEST/com"
cp -a "$SRC"/. "$DEST/com/"
echo "SDK instalado em $DEST"
echo "Confirma: ls $DEST/com/google/android/gms/play-services-home/17.1.0/"