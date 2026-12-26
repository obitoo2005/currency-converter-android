set -eu
mkdir -p captures
adb install Currency-Converter.apk
adb shell wm size 1080x2400
adb shell wm density 420
tap() {
  adb shell uiautomator dump /sdcard/view.xml >/dev/null
  adb exec-out cat /sdcard/view.xml > view.xml
  point=$(python3 - "$1" <<'PY'
import xml.etree.ElementTree as ET,sys,re
for n in ET.parse('view.xml').iter('node'):
    if sys.argv[1] in (n.get('text'),n.get('content-desc')):
        x,y,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
        print((x+r)//2,(y+b)//2)
        break
else: raise ValueError(sys.argv[1])
PY
)
  adb shell input tap $point
  sleep 1
}
capture() {
  sleep 1
  adb exec-out screencap -p > "captures/$mode-$1.png"
}
trap 'adb logcat -d -s AndroidRuntime:E | tail -100 > captures/errors.txt' EXIT
for mode in light dark; do
  adb shell am force-stop app.rates.pocket
  if [ "$mode" = light ]; then adb shell cmd uimode night no; else adb shell cmd uimode night yes; fi
  adb shell am start -W -n app.rates.pocket/.Main
  sleep 3
  capture convert
  tap Markets
  capture markets
  tap Stocks
  tap NOVA
  capture stock
  if [ "$mode" = light ]; then tap 'Save quote'; fi
  adb shell input keyevent 4
  sleep 1
  tap Saved
  capture saved
done
