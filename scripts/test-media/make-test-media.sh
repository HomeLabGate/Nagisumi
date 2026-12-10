#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Usage: scripts/test-media/make-test-media.sh  (needs ffmpeg, ImageMagick, soffice, zip)
# Output: scripts/test-media/out/{DCIM,Music,Movies,Documents,Download} (git-ignored). Push each to /sdcard/<dir>/NagisumiTest/.
# Generates synthetic Nagisumi suite test media (all generated content; no third-party media).
set -e
G=$(cd "$(dirname "$0")" && pwd); O=$G/out; rm -rf "$O"; mkdir -p $O/{DCIM,Music,Movies,Documents,Download}
F=/usr/share/fonts/noto/NotoSans-Regular.ttf; [ -f $F ] || F=$(fc-list : file | grep -m1 -i 'sans' | cut -d: -f1)
q(){ ffmpeg -hide_banner -loglevel error -y "$@"; }
# ---- images
i=0; for c in "#1d3557" "#2a9d8f" "#e76f51" "#6d597a" "#264653" "#8d99ae"; do i=$((i+1))
  magick -size 3000x4000 "gradient:$c-black" -font $F -fill white -pointsize 220 -gravity center -annotate 0 "Nagisumi test $i" -quality 88 $O/DCIM/IMG_2026120${i}_test.jpg; done
magick -size 4000x3000 plasma:fractal -blur 0x2 -quality 85 $O/DCIM/landscape_plasma.jpg
magick -size 8000x6000 gradient:navy-black -font $F -fill white -pointsize 400 -gravity center -annotate 0 "48 MP large" -quality 80 $O/DCIM/very_large_48mp.jpg
magick -size 1200x1200 radial-gradient:white-black $O/DCIM/radial.png
magick -size 1080x1350 gradient:teal-black -quality 85 $O/DCIM/portrait.webp
magick -size 1440x1920 gradient:orange-black -quality 70 $O/DCIM/photo.heic || true
magick -delay 30 -size 320x320 xc:red xc:green xc:blue -loop 0 $O/DCIM/animated.gif
: > $O/DCIM/zero_byte.jpg; head -c 4000 $O/DCIM/IMG_20261201_test.jpg > $O/DCIM/corrupt_truncated.jpg
python3 "$G/exif.py" $O/DCIM/IMG_20261201_test.jpg "2026:12:01 09:15:00" 1 35.6997 51.3380
python3 "$G/exif.py" $O/DCIM/IMG_20261202_test.jpg "2026:12:02 18:40:00" 6
python3 "$G/exif.py" $O/DCIM/landscape_plasma.jpg "2026:11:20 12:00:00" 1
q -f lavfi -i testsrc2=size=1080x1920:rate=30 -f lavfi -i sine=frequency=440 -t 6 -c:v libx264 -pix_fmt yuv420p -c:a aac -shortest $O/DCIM/VID_20261203_clip.mp4
# ---- audio: one album (3 tracks) + second artist + flac/ogg
magick -size 600x600 gradient:purple-black -font $F -fill white -pointsize 60 -gravity center -annotate 0 "Test Album" $G/cover.jpg
mk(){ q -f lavfi -i "sine=frequency=$1:duration=$2" -i $G/cover.jpg -map 0 -map 1 -c:a libmp3lame -b:a 128k -c:v mjpeg -id3v2_version 3 -disposition:v attached_pic -metadata title="$3" -metadata artist="$4" -metadata album="$5" -metadata track="$6" -metadata date=2026 -metadata genre=Test "$O/Music/$7"; }
mk 262 40 "Calm Water" "Nagisumi Test Ensemble" "Test Album" 1 "01 Calm Water.mp3"
mk 330 35 "Ink and Paper" "Nagisumi Test Ensemble" "Test Album" 2 "02 Ink and Paper.mp3"
mk 392 45 "Evening Rain" "Nagisumi Test Ensemble" "Test Album" 3 "03 Evening Rain.mp3"
mk 523 30 "Glass Bells" "Second Test Artist" "Other Album" 1 "Glass Bells.mp3"
q -f lavfi -i "sine=frequency=196:duration=30" -metadata title="Low Hum" -metadata artist="Second Test Artist" -metadata album="Other Album" -metadata track=2 "$O/Music/Low Hum.flac"
q -f lavfi -i "sine=frequency=880:duration=20" -c:a libvorbis -metadata title="High Tone" -metadata artist="Second Test Artist" -metadata album="Other Album" -metadata track=3 "$O/Music/High Tone.ogg"
# ---- video
q -f lavfi -i testsrc=size=1280x720:rate=30 -f lavfi -i sine=frequency=500 -t 20 -c:v libx264 -pix_fmt yuv420p -c:a aac -shortest $O/Movies/test_720p.mp4
printf '1\n00:00:01,000 --> 00:00:05,000\nEnglish subtitle line one\n\n2\n00:00:06,000 --> 00:00:12,000\nSecond subtitle line\n' > $G/en.srt
printf '1\n00:00:01,000 --> 00:00:05,000\nZweite Spur: deutscher Untertitel\n' > $G/de.srt
q -f lavfi -i smptebars=size=1920x1080:rate=25 -f lavfi -i sine=frequency=300 -i $G/en.srt -i $G/de.srt -t 20 -map 0 -map 1 -map 2 -map 3 -c:v libx264 -pix_fmt yuv420p -c:a aac -c:s srt -metadata:s:s:0 language=eng -metadata:s:s:1 language=ger -shortest $O/Movies/test_subtitles.mkv
cp $G/en.srt $O/Movies/test_720p.srt
q -f lavfi -i mandelbrot=size=640x360:rate=25 -t 10 -c:v libvpx-vp9 -b:v 500k $O/Movies/test_vp9.webm
q -f lavfi -i testsrc=size=640x360:rate=24 -f lavfi -i sine=frequency=660 -t 300 -c:v libx264 -preset veryfast -crf 32 -pix_fmt yuv420p -c:a aac -shortest $O/Movies/long_5min.mp4
head -c 200000 $O/Movies/test_720p.mp4 > $O/Movies/broken_truncated.mp4
# ---- documents
cat > $O/Documents/Welcome.md <<'EOF'
# Welcome to Nagisumi Notes

This is a **test note** with _Markdown_.

- bullet one
- bullet two
  - nested

1. first
2. second

> a quote

`inline code` and a [link](https://example.com).

| col | value |
|-----|-------|
| a   | 1     |
EOF
printf 'Shopping list\n- tea\n- rice\n- notebook\n' > $O/Documents/plain_note.txt
python3 - $O/Documents/long_line.md <<'EOF'
import sys; open(sys.argv[1],'w').write('# Long\n\n'+'word '*20000+'\n')
EOF
python3 - $O/Documents <<'EOF'
import sys,csv,random
d=sys.argv[1]; random.seed(1)
with open(d+'/grades.csv','w',newline='') as f:
    w=csv.writer(f); w.writerow(['Name','Math','Physics','Notes'])
    for i in range(60): w.writerow([f'Student {i+1}',random.randint(8,20),random.randint(8,20),'ok' if i%3 else 'needs review, follow up'])
with open(d+'/wide.tsv','w') as f:
    f.write('\t'.join(f'C{i}' for i in range(40))+'\n')
    for r in range(30): f.write('\t'.join(str(r*i) for i in range(40))+'\n')
EOF
# office via soffice from generated sources
T=$G/tmp; rm -rf $T; mkdir -p $T
pandoc_like(){ :; }
cat > $T/report.html <<'EOF'
<html><body><h1>Quarterly report</h1><h2>Summary</h2><p>Plain, <b>bold</b> and <i>italic</i> text.</p>
<ul><li>First bullet</li><li>Second bullet</li></ul>
<table border="1"><tr><th>Item</th><th>Value</th></tr><tr><td>Alpha</td><td>12</td></tr><tr><td>Beta</td><td>7</td></tr></table></body></html>
EOF
soffice --headless --convert-to docx:"MS Word 2007 XML" --outdir $O/Documents $T/report.html >/dev/null 2>&1
cp $O/Documents/grades.csv $T/budget.csv; soffice --headless --convert-to xlsx --outdir $T $T/budget.csv >/dev/null 2>&1 && cp $T/budget.xlsx $O/Documents/budget.xlsx
# pptx: 5 slides from images via soffice impress (odp->pptx through pdf import is messy): build from a pdf of slides
for s in 1 2 3 4 5; do magick -size 1600x900 gradient:"#203040"-black -font $F -fill white -pointsize 90 -gravity center -annotate 0 "Slide $s" $T/s$s.png; done
magick $T/s?.png $T/slides.pdf; soffice --headless --infilter=impress_pdf_import --convert-to pptx --outdir $T $T/slides.pdf >/dev/null 2>&1 && cp $T/slides.pptx $O/Documents/slides.pptx || true
# pdfs
for p in 1 2 3; do magick -size 1240x1754 xc:white -font $F -fill black -pointsize 60 -gravity north -annotate +0+200 "Test PDF page $p" $T/p$p.png; done
magick $T/p?.png $O/Documents/short.pdf
for p in $(seq -w 1 120); do magick -size 620x877 xc:white -font $F -fill black -pointsize 40 -gravity center -annotate 0 "Page $p of 120" $T/L$p.png; done
magick $T/L*.png -compress jpeg -quality 60 $O/Documents/large_120_pages.pdf
head -c 3000 $O/Documents/report.docx > $O/Documents/corrupt.docx
printf 'not a real format\n' > $O/Documents/unsupported.xyz
# ---- archives & downloads
(cd $O/Documents && zip -q ../Download/docs_bundle.zip Welcome.md plain_note.txt grades.csv short.pdf)
(cd $O/DCIM && tar czf ../Download/images.tar.gz radial.png portrait.webp animated.gif)
cp $O/Documents/short.pdf $O/Download/downloaded.pdf; cp $O/DCIM/radial.png $O/Download/downloaded_image.png
cp "$O/Music/01 Calm Water.mp3" $O/Download/downloaded_song.mp3; cp $O/Movies/test_vp9.webm $O/Download/downloaded_video.webm
rm -rf $T; du -sh $O/*
