#!/usr/bin/env bash
set -euo pipefail

# Optimiza un Samsung Galaxy S7 Edge (SM-G935F / Android 8.0) via ADB.
# Reversible ejecutando scripts/restore-s7edge.sh.

ADB="${ADB:-adb}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APK="$ROOT/docs/downloads/S7EdgeTurbo-v3.0.apk"

if ! command -v "$ADB" >/dev/null 2>&1; then
  echo "Error: adb no esta en PATH. Instala Android platform-tools o define ADB=/ruta/a/adb."
  exit 1
fi

SERIAL="${1:-$($ADB devices -l | awk '/hero2lte|G935/ && $2=="device" {print $1; exit}')}"
if [ -z "$SERIAL" ]; then
  echo "No se detecto un Galaxy S7 Edge autorizado por USB."
  echo "Verifica Depuracion USB (*#0808# -> MTP + ADB) y acepta la huella en pantalla."
  exit 1
fi

MODEL="$($ADB -s "$SERIAL" shell getprop ro.product.model | tr -d '\r')"
SDK="$($ADB -s "$SERIAL" shell getprop ro.build.version.sdk | tr -d '\r')"
echo "Dispositivo: $MODEL (SDK $SDK)"
if [ "$SDK" != "26" ]; then
  echo "Aviso: este script esta probado en Android 8.0 (SDK 26). Detectado SDK $SDK."
fi

echo "Aplicando ajustes de red, rendimiento y pantalla..."
$ADB -s "$SERIAL" shell '
  settings put system screen_off_timeout 300000
  settings put secure lock_screen_lock_after_timeout 30000
  settings put global stay_on_while_plugged_in 7

  settings put global wifi_verbose_logging_enabled 0
  settings put global wifi_scan_always_enabled 0
  settings put global ble_scan_always_enabled 0
  settings put global wifi_networks_available_notification_on 0
  settings put global wifi_wakeup_enabled 0
  settings put global wifi_sleep_policy 2
  settings put global wifi_watchdog_poor_network_test_enabled 0
  settings put global mobile_data_always_on 0
  settings put global network_recommendations_enabled 0

  settings put global tcp_default_init_rwnd 60
  settings put global wifi_max_dhcp_retry_count 3
  settings put global device_idle_constants "light_after_inactive_to=60000,light_pre_idle_to=60000,inactive_to=300000,sensing_to=0,locating_to=0,motion_inactive_to=60000"
  settings put global activity_manager_constants "max_cached_processes=16,background_settle_time=10000,bg_start_timeout=15000"
  settings put global window_animation_scale 0.25
  settings put global transition_animation_scale 0.25
  settings put global animator_duration_scale 0.25
  settings put global restricted_device_performance "0, 0"
  settings put secure send_action_app_error 0
  settings put global send_action_app_error 0
  settings put global activity_starts_logging_enabled 0
  settings put global app_standby_enabled 1
  settings put secure long_press_timeout 250
  settings put secure multi_press_timeout 250
  settings put system reduce_animations 1
  settings put system aod_mode 0
  settings put global edge_enable 0
  svc nfc disable >/dev/null 2>&1 || true
'

PKGS=(
  com.facebook.appmanager com.facebook.services com.facebook.system
  com.dsi.ant.plugins.antplus com.dsi.ant.sample.acquirechannels com.dsi.ant.server com.dsi.ant.service.socket
  flipboard.boxer.app com.samsung.android.widgetapp.briefing
  com.samsung.android.widgetapp.yahooedge.finance com.samsung.android.widgetapp.yahooedge.news com.samsung.android.widgetapp.yahooedge.sport
  com.samsung.android.svoice com.samsung.svoice.sync com.samsung.android.voicewakeup
  com.sec.svoice.lang.de_DE com.sec.svoice.lang.en_GB com.sec.svoice.lang.en_US
  com.sec.svoice.lang.es_ES com.sec.svoice.lang.fr_FR com.sec.svoice.lang.it_IT com.sec.svoice.lang.ru_RU
  com.samsung.android.hmt.vrsvc com.samsung.android.app.mirrorlink com.samsung.android.drivelink.stub
  com.mobeam.barcodeService com.sec.android.cover.ledcover com.samsung.android.app.watchmanagerstub
  com.samsung.android.app.withtv
  com.samsung.android.sdk.professionalaudio.app.audioconnectionservice com.samsung.android.sdk.professionalaudio.utility.jammonitor
  com.google.android.music com.google.android.videos com.google.android.talk
  com.google.android.feedback com.google.android.printservice.recommendation
  com.microsoft.office.word com.microsoft.office.excel com.microsoft.office.powerpoint
  com.enhance.gameservice com.sec.android.diagmonagent com.samsung.android.rubin.app
  com.samsung.android.beaconmanager com.samsung.android.intelligenceservice2 com.samsung.android.mateagent
  com.samsung.android.svcagent com.samsung.android.voc com.sec.spp.push com.sec.android.preloadinstaller
  com.sec.android.widgetapp.webmanual com.samsung.safetyinformation com.samsung.android.keyguardwallpaperupdator
  com.samsung.android.networkdiagnostic com.samsung.android.bbc.bbcagent com.samsung.android.securitylogagent
  com.samsung.android.sm.devicesecurity com.samsung.android.spayfw com.sec.android.app.chromecustomizations
  com.android.providers.partnerbookmarks com.android.bookmarkprovider
  com.android.dreams.basic com.android.dreams.phototable com.android.egg
  com.samsung.android.app.camera.sticker.facear.preload com.samsung.android.app.camera.sticker.stamp.preload
  com.samsung.android.stickercenter com.samsung.android.oneconnect
  com.samsung.android.allshare.service.fileshare com.samsung.android.allshare.service.mediashare
  com.samsung.android.app.simplesharing com.sec.android.soagent com.wssyncmldm
  com.samsung.android.app.aodservice com.samsung.android.app.cocktailbarservice
  com.samsung.android.app.appsedge com.samsung.android.app.clipboardedge com.samsung.android.app.taskedge
  com.samsung.android.app.sbrowseredge com.samsung.android.service.peoplestripe
  com.sec.android.easyMover com.sec.android.easyMover.Agent com.samsung.android.scloud
  com.sec.android.app.samsungapps com.sec.android.widgetapp.samsungapps com.sec.android.app.billing
  com.samsung.android.themestore com.samsung.android.themecenter
  com.samsung.knox.securefolder com.samsung.knox.securefolder.setuppage
  com.samsung.android.knox.containeragent com.samsung.android.knox.containercore
  com.sec.enterprise.knox.attestation com.sec.enterprise.knox.cloudmdm.smdms com.knox.vpn.proxyhandler
  com.samsung.android.samsungpass com.samsung.android.samsungpassautofill com.samsung.android.fmm
  com.sec.android.app.sbrowser com.samsung.android.email.provider com.samsung.android.calendar
  com.samsung.android.app.memo com.sec.android.app.voicenote com.sec.android.app.dictionary
  com.sec.android.app.magnifier com.samsung.android.easysetup com.sec.android.easyonehand
  com.sec.android.widgetapp.easymodecontactswidget com.samsung.android.game.gamehome com.samsung.android.game.gametools
  com.samsung.android.app.galaxyfinder com.samsung.android.smartface com.samsung.android.smartmirroring
  com.samsung.android.app.interactivepanoramaviewer com.samsung.android.app.motionpanoramaviewer
  com.samsung.android.app.selfmotionpanoramaviewer com.sec.android.gallery3d.panorama360view
  com.samsung.app.highlightplayer com.samsung.app.newtrim com.samsung.app.slowmotion
  com.samsung.storyservice com.samsung.faceservice com.samsung.ipservice com.samsung.mlp com.samsung.dcmservice
  com.samsung.enhanceservice com.samsung.android.mobileservice com.samsung.android.coreapps
  com.samsung.android.communicationservice com.samsung.android.personalpage.service
  com.samsung.android.shortcutbackupservice com.samsung.android.app.advsounddetector
  com.samsung.android.app.accesscontrol com.samsung.android.app.assistantmenu com.samsung.android.app.talkback
  com.samsung.android.universalswitch com.samsung.android.samsungpositioning
  com.samsung.android.smartcallprovider com.hiya.star com.sec.android.service.health
  com.sec.android.daemonapp com.samsung.SMT com.android.bips com.android.printspooler
  com.android.wallpaper.livepicker com.android.apps.tag
  com.samsung.android.app.filterinstaller com.samsung.android.provider.filterprovider
  com.samsung.android.provider.stickerprovider com.samsung.android.sdk.handwriting
  com.samsung.android.providers.context com.samsung.android.da.daagent
  com.samsung.android.mdm com.samsung.klmsagent com.policydm
  com.sec.enterprise.mdm.vpn com.sec.enterprise.mdm.services.simpin com.samsung.aasaservice
  com.samsung.android.app.soundpicker com.sec.android.splitsound com.sec.hearingadjust
  com.sec.android.app.personalization com.sec.android.app.vepreload
  com.sec.android.mimage.photoretouching com.sec.android.ofviewer com.sec.android.app.quicktool
  com.sec.android.app.ringtoneBR com.sec.android.app.safetyassurance com.sec.android.app.applinker
  com.sec.android.app.apex com.sec.android.app.parser com.sec.android.uibcvirtualsoftkey
  com.sec.bcservice com.sec.mldapchecker com.sec.imslogger com.sec.epdgtestapp
  com.sec.app.RilErrorNotifier com.sec.vsimservice com.wsomacp com.wssnps
  com.samsung.crane com.samsung.android.app.color
  com.monotype.android.font.chococooky com.monotype.android.font.cooljazz
  com.monotype.android.font.foundation com.monotype.android.font.rosemary
  com.android.bluetoothmidiservice com.android.companiondevicemanager com.android.stk com.android.stk2
  com.android.wallpaperbackup com.android.calllogbackup com.android.sharedstoragebackup
  com.android.backupconfirm com.android.cts.ctsshim com.android.cts.priv.ctsshim
  com.android.htmlviewer com.android.nfc com.google.android.onetimeinitializer
  com.google.android.partnersetup com.google.android.setupwizard
  com.sec.android.app.SecSetupWizard com.sec.android.AutoPreconfig
  com.sec.android.app.sysscope com.samsung.android.location com.sec.location.nsflp2
)

echo "Desactivando bloatware seguro para usuario 0 (${#PKGS[@]} paquetes)..."
REMOVED=0
for p in "${PKGS[@]}"; do
  if $ADB -s "$SERIAL" shell pm uninstall --user 0 "$p" 2>/dev/null | grep -q "Success"; then
    REMOVED=$((REMOVED + 1))
  elif $ADB -s "$SERIAL" shell pm disable-user --user 0 "$p" 2>/dev/null | grep -qi "disabled"; then
    REMOVED=$((REMOVED + 1))
  fi
done
echo "Paquetes limpiados: $REMOVED"

if [ -f "$APK" ]; then
  echo "Instalando S7 Edge Turbo v3.0, permisos nativos y Quick Settings Tile..."
  $ADB -s "$SERIAL" install -r -g "$APK" >/dev/null
  $ADB -s "$SERIAL" shell '
    pm grant com.s7edge.turbo android.permission.WRITE_SECURE_SETTINGS
    pm grant com.s7edge.turbo android.permission.READ_EXTERNAL_STORAGE
    pm grant com.s7edge.turbo android.permission.WRITE_EXTERNAL_STORAGE
    pm grant com.s7edge.turbo android.permission.ACCESS_COARSE_LOCATION
    cmd appops set com.s7edge.turbo GET_USAGE_STATS allow
    cmd appops set com.s7edge.turbo WRITE_SETTINGS allow
    cmd package compile -m speed com.s7edge.turbo >/dev/null 2>&1 || true
    cmd package compile -m speed com.sec.android.app.launcher >/dev/null 2>&1 || true
    cmd package compile -m speed com.android.systemui >/dev/null 2>&1 || true
    cur_tiles=$(settings get secure sysui_qs_tiles)
    tile="custom(com.s7edge.turbo/.TurboTileService)"
    case "$cur_tiles" in
      *"$tile"*) ;;
      *) settings put secure sysui_qs_tiles "Wifi,$tile,${cur_tiles#Wifi,}" ;;
    esac
  '
fi

echo "Limpiando caches y ejecutando fstrim..."
$ADB -s "$SERIAL" shell '
  pm trim-caches 999999999999 >/dev/null 2>&1 || true
  sm fstrim >/dev/null 2>&1 || true
  am kill-all >/dev/null 2>&1 || true
'
echo "Listo. Reinicia el S7 Edge una vez para arrancar limpio."

