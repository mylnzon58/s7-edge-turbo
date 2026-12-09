#!/usr/bin/env bash
set -euo pipefail

# Abre en Google Play Store del Galaxy S7 Edge las apps actuales y juegos destacados.
# Uso: ./scripts/open-playstore-pack.sh [package_id]

ADB="${ADB:-adb}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MANIFEST="$ROOT/docs/playstore.json"
ONLY_PKG="${1:-}"

SERIAL="$($ADB devices -l | awk '/hero2lte|G935/ && $2=="device" {print $1; exit}')"
if [ -z "$SERIAL" ]; then
  echo "No se detecto un Galaxy S7 Edge autorizado por USB."
  exit 1
fi

python3 - "$MANIFEST" "$ADB" "$SERIAL" "$ONLY_PKG" << 'PY'
import json, subprocess, sys

manifest_path, adb, serial, only_pkg = sys.argv[1:5]
with open(manifest_path, encoding="utf-8") as f:
    items = json.load(f)

if only_pkg:
    items = [x for x in items if x["package"] == only_pkg]

installed = set(
    subprocess.check_output([adb, "-s", serial, "shell", "pm", "list", "packages"])
    .decode("utf-8", "ignore")
    .replace("\r", "")
    .splitlines()
)

for item in items:
    pkg = item["package"]
    if f"package:{pkg}" in installed:
        print(f"Ya instalado: {item['name']} ({pkg})")
        continue
    print(f"Abriendo Play Store -> {item['name']} ({pkg})")
    subprocess.run([
        adb, "-s", serial, "shell", "am", "start",
        "-a", "android.intent.action.VIEW",
        "-d", f"market://details?id={pkg}"
    ], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if only_pkg:
        break
    ans = input("Pulsa Enter para abrir el siguiente (o escribe 'q' para salir): ").strip().lower()
    if ans == "q":
        break
PY
