set -e
adb install "$(find apk -name '*debug.apk')"
for s in home apps wall settings; do
  adb shell am start -S -n app.gorizont/.MainActivity --es screen $s
  sleep 8
  adb exec-out screencap -p > $s.png
done
