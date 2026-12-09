#!/usr/bin/env bash
set -euo pipefail

# Descarga e instala los 45 juegos ARM64 (Android 8.0) desde F-Droid oficial en un Galaxy S7 Edge.
# Uso: ./scripts/install-pack.sh [categoria]
# Categorias: "Educativos", "Construcción", "Modernos y 3D", "Clásicos y Puzzles"

ADB="${ADB:-adb}"
CATEGORY="${1:-}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MANIFEST="$ROOT/docs/games.json"
CACHE="$ROOT/apks_cache"
mkdir -p "$CACHE"

if ! command -v "$ADB" >/dev/null 2>&1; then
  echo "Error: adb no encontrado en PATH."
  exit 1
fi

SERIAL="$($ADB devices -l | awk '/hero2lte|G935/ && $2=="device" {print $1; exit}')"
if [ -z "$SERIAL" ]; then
  echo "No se detecto un Galaxy S7 Edge autorizado por USB."
  exit 1
fi

python3 - "$MANIFEST" "$CACHE" "$ADB" "$SERIAL" "$CATEGORY" << 'PY'
import json, os, subprocess, sys, urllib.request

manifest_path, cache_dir, adb, serial, cat_filter = sys.argv[1:6]
with open(manifest_path, encoding="utf-8") as f:
    games = json.load(f)

if cat_filter:
    games = [g for g in games if g["category"].lower() == cat_filter.lower()]

installed = set(
    subprocess.check_output([adb, "-s", serial, "shell", "pm", "list", "packages", "-3"])
    .decode("utf-8", "ignore")
    .replace("\r", "")
    .splitlines()
)

ok = skip = fail = 0
for idx, g in enumerate(games, 1):
    pkg = g["package"]
    if f"package:{pkg}" in installed:
        print(f"[{idx}/{len(games)}] Ya instalado: {g['name']}")
        skip += 1
        continue
    apk_path = os.path.join(cache_dir, f"{pkg}_{g['versionCode']}.apk")
    if not os.path.exists(apk_path) or os.path.getsize(apk_path) < 10000:
        print(f"[{idx}/{len(games)}] Descargando {g['name']} ({g['sizeMb']} MB)...")
        req = urllib.request.Request(g["apkUrl"], headers={"User-Agent": "Mozilla/5.0"})
        with urllib.request.urlopen(req, timeout=90) as r, open(apk_path, "wb") as out:
            while True:
                chunk = r.read(65536)
                if not chunk:
                    break
                out.write(chunk)
    print(f"[{idx}/{len(games)}] Instalando {g['name']}...")
    res = subprocess.run([adb, "-s", serial, "install", "-r", apk_path], capture_output=True, text=True)
    if "Success" in res.stdout:
        subprocess.run([adb, "-s", serial, "shell", "cmd", "appops", "set", pkg, "RUN_IN_BACKGROUND", "ignore"],
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        ok += 1
    else:
        print(f"  Error en {g['name']}: {(res.stdout + res.stderr).strip()}")
        fail += 1

subprocess.run([adb, "-s", serial, "shell", "pm", "trim-caches", "999999999999"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
subprocess.run([adb, "-s", serial, "shell", "sm", "fstrim"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
print(f"\nFinalizado -> Instalados: {ok} | Ya estaban: {skip} | Errores: {fail}")
PY

