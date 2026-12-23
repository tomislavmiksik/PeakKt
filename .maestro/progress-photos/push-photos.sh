#!/usr/bin/env bash
# Draws the made-up pictures the progress-photos flows (changes 0044 and 0045, TOM-113) pick in Android's
# photo picker, and copies them to the emulator's Pictures/PeakTest. Maestro can't put a file on the
# device, so run this before those flows:
#   .maestro/progress-photos/push-photos.sh            (emulator-5554)
#   ANDROID_SERIAL=emulator-5558 .maestro/progress-photos/push-photos.sh
# Plain shapes on a plain background, never a person and never a real photo:
#   peak-first.png    a circle, taken 56 days ago at 08:30, with a made-up location
#   peak-latest.png   a square, taken yesterday at 09:15
#   peak-damaged.jpg  not a picture, though its name says so, saved today at 07:05
# The flows find them in the picker by those times.
# Dates count back from today. Needs only bash, Python 3's standard library and adb.
set -euo pipefail

serial="${ANDROID_SERIAL:-emulator-5554}"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT

python3 - "$out" <<'PY'
import datetime, struct, sys, zlib

WIDTH, HEIGHT = 600, 800

def chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

def exif(taken):
    """A TIFF block with DateTimeOriginal, its UTC offset, and a latitude and longitude (45 N, 15 E)."""
    def entry(tag, kind, count, value):
        return struct.pack(">HHI", tag, kind, count) + value
    def ifd(entries):
        return struct.pack(">H", len(entries)) + b"".join(entries) + struct.pack(">I", 0)
    ifd0, sub, gps, data = 8, 38, 68, 122
    degrees = lambda n: struct.pack(">6I", n, 1, 0, 1, 0, 1)
    return (
        b"MM\0*" + struct.pack(">I", ifd0)
        + ifd([entry(0x8769, 4, 1, struct.pack(">I", sub)), entry(0x8825, 4, 1, struct.pack(">I", gps))])
        + ifd([entry(0x9003, 2, 20, struct.pack(">I", data)), entry(0x9011, 2, 7, struct.pack(">I", data + 68))])
        + ifd([
            entry(1, 2, 2, b"N\0\0\0"), entry(2, 5, 3, struct.pack(">I", data + 20)),
            entry(3, 2, 2, b"E\0\0\0"), entry(4, 5, 3, struct.pack(">I", data + 44)),
        ])
        + taken.strftime("%Y:%m:%d %H:%M:%S").encode() + b"\0" + degrees(45) + degrees(15) + offset(taken)
    )

def offset(taken):
    """The UTC offset at that time, "+01:00": without one Android doesn't keep when a picture was taken."""
    text = taken.astimezone().strftime("%z")
    return f"{text[:3]}:{text[3:]}\0".encode()

def draw(name, background, colour, inside, taken):
    rows = b"".join(
        b"\0" + b"".join(bytes(colour if inside(x, y) else background) for x in range(WIDTH)) for y in range(HEIGHT)
    )
    with open(f"{sys.argv[1]}/{name}", "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">2I5B", WIDTH, HEIGHT, 8, 2, 0, 0, 0))
                + chunk(b"eXIf", exif(taken)) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b""))

def day(ago, hour, minute):
    return datetime.datetime.combine(datetime.date.today() - datetime.timedelta(ago), datetime.time(hour, minute))

draw("peak-first.png", (214, 226, 220), (96, 125, 139),
     lambda x, y: (x - 300) ** 2 + (y - 400) ** 2 < 200 ** 2, day(56, 8, 30))
draw("peak-latest.png", (232, 222, 208), (141, 110, 99),
     lambda x, y: 150 < x < 450 and 250 < y < 550, day(1, 9, 15))
with open(f"{sys.argv[1]}/peak-damaged.jpg", "w") as f:
    f.write("not a picture\n" * 50)
PY

# Every adb call gets a time limit, so a stuck device can't hold the emulator lock.
adb_limited() { perl -e 'alarm 60; exec @ARGV' adb -s "$serial" "$@"; }

folder=/sdcard/Pictures/PeakTest
adb_limited shell mkdir -p "$folder"
for file in peak-first.png peak-latest.png peak-damaged.jpg; do
  adb_limited push "$out/$file" "$folder/$file" >/dev/null
  [ "$file" != peak-damaged.jpg ] || adb_limited shell "touch -d \"\$(date +%Y-%m-%d) 07:05:00\" $folder/$file"
  # So the photo picker lists it right away.
  adb_limited shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE \
    -d "file://$folder/$file" >/dev/null 2>&1 || true
done
listed="$(adb_limited shell content query --uri content://media/external/images/media \
  --projection _display_name | grep -c 'peak-' || true)"
[ "$listed" -ge 3 ] || { echo "Only $listed of 3 pictures are in the phone's media list" >&2; exit 1; }
echo "Pushed 3 made-up pictures to $serial:$folder"
