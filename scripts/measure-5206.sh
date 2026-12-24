#!/usr/bin/env bash
# Temporary: records the screen while CreateProfileScreen opens and closes; prints each frame's brightness and a contact sheet.
P=com.yandey.kmplate.dev
adb shell settings put global window_animation_scale 1
adb shell settings put global transition_animation_scale 1
adb shell settings put global animator_duration_scale 1
adb install -r "$(find androidApp/build/outputs/apk/dev/debug -name '*.apk' | head -1)" | tail -1
tap() { # by text or description
  for _ in 1 2 3 4 5 6 7 8; do
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1; adb pull /sdcard/ui.xml ui.xml > /dev/null 2>&1
    xy=$(python3 - "$1" <<'PY'
import re,sys
s=open('ui.xml').read()
for n in re.findall(r'<node [^>]*>',s):
    if re.search(r'(text|content-desc)="[^"]*'+re.escape(sys.argv[1]),n):
        a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
PY
)
    [ -n "$xy" ] && { [ "$2" = print ] && echo "$xy" || adb shell input tap $xy; return 0; }
    sleep 2
  done; echo "not found: $1"; grep -o 'text="[^"]*"' ui.xml | head -30; return 1
}
adb shell am start -W -n $P/com.yandey.kmplate.MainActivity | grep TotalTime; sleep 15
for run in 1 2 3; do
  tap "More options"; sleep 2
  item=$(tap "$ITEM" print); echo "item at $item"
  adb shell screenrecord --time-limit 14 --bit-rate 8000000 /sdcard/r.mp4 & rec=$!
  sleep 3; adb shell input tap $item; sleep 5; adb shell input keyevent 4; wait $rec; sleep 1
  adb pull /sdcard/r.mp4 r$run.mp4 | tail -1
  rm -rf f; mkdir f; ffmpeg -loglevel error -i r$run.mp4 -vsync 0 -vf "scale=180:-1" f/%04d.png
  echo "##### run $run"; ffprobe -loglevel error -show_entries frame=pts_time -of csv=p=0 r$run.mp4 | tr -d ',' > t.txt
  python3 - $run <<'PY'
import glob,sys
from PIL import Image,ImageStat
fs=sorted(glob.glob('f/*.png')); ts=[l.strip() for l in open('t.txt')]
L=[ImageStat.Stat(Image.open(f).convert('L').crop((0,20,180,380))).mean[0] for f in fs]
print(' '.join(f'{t}:{l:.0f}' for t,l in zip(ts,L)))
black=[i for i,l in enumerate(L) if l<8]
print('frames',len(L),'black',len(black),black[:1],black[-1:])
if black:
    pick=list(range(max(0,black[0]-6),black[0]+2))+list(range(black[-1]-1,min(len(fs),black[-1]+15)))
    ims=[Image.open(fs[i]).convert('RGB') for i in pick]; w,h=ims[0].size
    sheet=Image.new('RGB',(w*8,h*((len(ims)+7)//8)))
    for k,im in enumerate(ims): sheet.paste(im,((k%8)*w,(k//8)*h))
    sheet.save(f'sheet{sys.argv[1]}.jpg',quality=55); print('picked',pick)
PY
  echo "B64-$run $(base64 -w0 sheet$run.jpg)"
done
