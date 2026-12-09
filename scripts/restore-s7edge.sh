#!/usr/bin/env bash
set -euo pipefail

# Restaura ajustes y paquetes originales de usuario 0 en Galaxy S7 Edge (SM-G935F).
ADB="${ADB:-adb}"
SERIAL="${1:-$($ADB devices -l | awk '/hero2lte|G935/ && $2=="device" {print $1; exit}')}"

if [ -z "$SERIAL" ]; then
  echo "No se detecto un Galaxy S7 Edge autorizado por USB."
  exit 1
fi

$ADB -s "$SERIAL" shell '
  settings put system screen_off_timeout 30000
  settings put secure lock_screen_lock_after_timeout 5000
  settings delete global window_animation_scale
  settings delete global transition_animation_scale
  settings delete global animator_duration_scale
  settings delete global device_idle_constants
  settings delete global activity_manager_constants
  settings delete global tcp_default_init_rwnd
  settings put global restricted_device_performance "1, 1"
  settings put global wifi_verbose_logging_enabled 0
  settings put global wifi_scan_always_enabled 1
  settings put global ble_scan_always_enabled 1
  settings put global wifi_networks_available_notification_on 1
  settings put global wifi_wakeup_enabled 1
  settings put global network_recommendations_enabled 1
  settings put secure send_action_app_error 1
  settings put global send_action_app_error 1
  settings put secure long_press_timeout 500
  settings put system aod_mode 1
  settings put global edge_enable 1
  svc nfc enable >/dev/null 2>&1 || true
'

# Reinstala cualquier paquete desinstalado para user 0 que exista en /system
for p in $($ADB -s "$SERIAL" shell pm list packages -u | cut -d: -f2 | tr -d '\r'); do
  $ADB -s "$SERIAL" shell cmd package install-existing "$p" >/dev/null 2>&1 || true
  $ADB -s "$SERIAL" shell pm enable "$p" >/dev/null 2>&1 || true
done

echo "Restauracion completada. Reinicia el dispositivo."

