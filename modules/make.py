import os,zipfile
os.makedirs('out',exist_ok=True)

UB='''#!/sbin/sh
umask 022
OUTFD=$2
ZIPFILE=$3
mount /data 2>/dev/null
if [ ! -f /data/adb/magisk/util_functions.sh ]; then
  echo "Install this from the Magisk app"
  exit 1
fi
. /data/adb/magisk/util_functions.sh
install_module
exit 0
'''
WAIT='''#!/system/bin/sh
# Runs once, after the first start with this module. Later changes you make in Settings are kept.
MODDIR=${0%/*}
[ -f "$MODDIR/applied" ] && exit 0
until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 2; done
sleep 10
'''
DONE='\ntouch "$MODDIR/applied"\n'
THEME='''settings put secure theme_customization_overlay_packages '{"android.theme.customization.system_palette":"9E9E9E","android.theme.customization.accent_color":"9E9E9E","android.theme.customization.color_source":"preset","android.theme.customization.theme_style":"MONOCHROMATIC"}'
cmd uimode night yes'''
PRIV='''settings put global private_dns_specifier dns.adguard-dns.com
settings put global private_dns_mode hostname
settings put global wifi_scan_always_enabled 0
settings put global ble_scan_always_enabled 0
settings put secure lock_screen_allow_private_notifications 0'''
APPS='#!/system/bin/sh\nuntil [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 2; done\npm grant os.osmium.privacy android.permission.WRITE_SECURE_SETTINGS\n'
# The first start picks Osmium Home as the launcher. The marker keeps a launcher you choose later.
HOME='''
if [ ! -f "$MODDIR/applied" ]; then
  sleep 10
  cmd package set-home-activity os.osmium.home/.MainActivity && touch "$MODDIR/applied"
fi
'''
# Some phones show the extra lenses only to apps on a list. The list may hold 91 letters, so ours goes first and the rest while they fit.
LENS='''#!/system/bin/sh
for p in vendor.camera.aux.packagelist persist.vendor.camera.aux.packagelist persist.vendor.camera.privapp.list; do
  old=$(getprop $p)
  [ -n "$old" ] || continue
  new=os.osmium.stock.camera
  for a in $(echo "$old" | tr ',' ' '); do
    [ "$a" = os.osmium.stock.camera ] && continue
    try="$new,$a"
    [ ${#try} -le 91 ] && new="$try"
  done
  resetprop -n $p "$new"
done
'''
# The signed stock camera with Pro controls goes in stock/out; stock/ builds it.
CAMERA={'system/app/OsmiumStockCamera/OsmiumStockCamera.apk':open('../stock/out/OsmiumStockCamera.apk','rb').read()}
# Raise a module's number when its content changes.
CODE={'Osmium-05-apps':3}
def app(n): return {f'system/app/Osmium{n}/Osmium{n}.apk':open(f'../apps/out/Osmium{n}.apk','rb').read()}
mods={
'Osmium-01-boot-animation':('Boot animation','Osmium dot boot animation',{'system/product/media/bootanimation.zip':open('../boot-animation/bootanimation.zip','rb').read()}),
'Osmium-02-monochrome-theme':('Monochrome theme','System-wide black and white colours, dark mode on',{'service.sh':WAIT+THEME+DONE,'uninstall.sh':'#!/system/bin/sh\n(until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 2; done; settings delete secure theme_customization_overlay_packages; cmd uimode night auto) &\n'}),
'Osmium-03-privacy-defaults':('Privacy defaults','Tracker-blocking DNS, no background Wi-Fi/Bluetooth scanning, private lock screen',{'service.sh':WAIT+PRIV+DONE,'uninstall.sh':'#!/system/bin/sh\n(until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 2; done; settings put global private_dns_mode opportunistic; settings delete global private_dns_specifier; settings put secure lock_screen_allow_private_notifications 1) &\n'}),
'Osmium-04-privacy-app':('Osmium Privacy','Privacy app, Settings page and Lockdown tile',{'system/app/OsmiumPrivacy/OsmiumPrivacy.apk':open('../apps/privacy/OsmiumPrivacy.apk','rb').read(),'service.sh':APPS}),
'Osmium-05-apps':('Osmium apps','Home, Gallery, Camera and Themes as part of the system',{**app('Home'),**app('Gallery'),**CAMERA,**app('Themes'),'post-fs-data.sh':LENS,'service.sh':APPS.replace('#!/system/bin/sh\n','#!/system/bin/sh\nMODDIR=${0%/*}\n').replace('os.osmium.privacy','os.osmium.themes')+HOME}),
}
for f,(name,desc,files) in mods.items():
    with zipfile.ZipFile(f'out/{f}.zip','w',zipfile.ZIP_DEFLATED) as z:
        z.writestr('module.prop',f'id=osmium_{f[10:].replace("-","_")}\nname={name if name.startswith('Osmium') else 'Osmium '+name}\nversion=1.0\nversionCode={CODE.get(f,2)}\nauthor=Osmium\ndescription={desc}\n')
        z.writestr('META-INF/com/google/android/update-binary',UB);z.writestr('META-INF/com/google/android/updater-script','#MAGISK\n')
        for p,d in files.items(): z.writestr(p,d)
