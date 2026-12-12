#!/usr/bin/env bash
set -euo pipefail

DIST_DIR="${1:?usage: sign-release.sh <dist-dir>}"
: "${ANDROID_HOME:?ANDROID_HOME is required}"
: "${ANDROID_KEYSTORE_BASE64:?ANDROID_KEYSTORE_BASE64 is required}"
: "${ANDROID_KEYSTORE_PASSWORD:?ANDROID_KEYSTORE_PASSWORD is required}"
: "${ANDROID_KEY_ALIAS:?ANDROID_KEY_ALIAS is required}"
: "${ANDROID_KEY_PASSWORD:?ANDROID_KEY_PASSWORD is required}"

BUILD_TOOLS_VERSION="${BUILD_TOOLS_VERSION:-36.0.0}"
TOOLS="$ANDROID_HOME/build-tools/$BUILD_TOOLS_VERSION"
EXPECTED_APK_COUNT="${EXPECTED_APK_COUNT:-5}"

for tool in zipalign apksigner; do
  if [ ! -x "$TOOLS/$tool" ]; then
    echo "Missing Android build tool: $TOOLS/$tool" >&2
    exit 1
  fi
done

umask 077
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

printf '%s' "$ANDROID_KEYSTORE_BASE64" | base64 -d > "$TMP_DIR/release.keystore"

METADATA_LIST="$TMP_DIR/metadata.list"
: > "$METADATA_LIST"
for root in app/build/outputs/apk copyevo/build/outputs/apk; do
  if [ -d "$root" ]; then
    find "$root" -type f -path '*/release/output-metadata.json' >> "$METADATA_LIST"
  fi
done
sort -o "$METADATA_LIST" "$METADATA_LIST"
if [ ! -s "$METADATA_LIST" ]; then
  echo "No release output-metadata.json found. Run the release build first." >&2
  exit 1
fi
mapfile -t METADATA_FILES < "$METADATA_LIST"

python3 - "${METADATA_FILES[@]}" > "$TMP_DIR/apks.tsv" <<'PY'
import json
import pathlib
import sys

for raw in sys.argv[1:]:
    metadata_path = pathlib.Path(raw)
    data = json.loads(metadata_path.read_text(encoding="utf-8"))
    module = metadata_path.parts[0]
    for element in data.get("elements", []):
        if element.get("type") != "SINGLE":
            continue
        source = metadata_path.parent / element["outputFile"]
        version_name = str(element.get("versionName") or "")
        if not version_name:
            raise SystemExit(f"Missing versionName in {metadata_path}")
        file_version = version_name.replace("-miuix", "")
        prefix = "SearchEVO-MIUIX" if module == "app" else "CopyEVO"
        output = f"{prefix}-{file_version}-release.apk"
        print(f"{source}\t{output}")
PY

COUNT="$(wc -l < "$TMP_DIR/apks.tsv")"
if [ "$COUNT" -ne "$EXPECTED_APK_COUNT" ]; then
  echo "Expected $EXPECTED_APK_COUNT release APKs, found $COUNT:" >&2
  cat "$TMP_DIR/apks.tsv" >&2
  exit 1
fi

mkdir -p "$DIST_DIR"
while IFS=$'\t' read -r source output_name; do
  if [ ! -f "$source" ]; then
    echo "Missing unsigned APK: $source" >&2
    exit 1
  fi
  rm -f "$TMP_DIR/aligned.apk"
  "$TOOLS/zipalign" -f -P 16 4 "$source" "$TMP_DIR/aligned.apk"
  "$TOOLS/apksigner" sign \
    --ks "$TMP_DIR/release.keystore" \
    --ks-key-alias "$ANDROID_KEY_ALIAS" \
    --ks-pass env:ANDROID_KEYSTORE_PASSWORD \
    --key-pass env:ANDROID_KEY_PASSWORD \
    --v4-signing-enabled false \
    --out "$DIST_DIR/$output_name" \
    "$TMP_DIR/aligned.apk"
  "$TOOLS/zipalign" -c -P 16 4 "$DIST_DIR/$output_name"
  "$TOOLS/apksigner" verify --verbose --print-certs "$DIST_DIR/$output_name"
  echo "Signed $output_name"
done < "$TMP_DIR/apks.tsv"

(
  cd "$DIST_DIR"
  sha256sum ./*.apk > SHA256SUMS.txt
)
