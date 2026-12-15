"""يبني فيديو الشرح من لقطات الشاشات + ملفات الصوت."""
import glob
import os
import subprocess

OUT = "/tmp/video"
os.makedirs(OUT, exist_ok=True)
SHOTS = "/tmp/shots"
DL = "/downloads"

# ملفات الصوت بالترتيب
wavs = [
    DL + "/speech-20261215-182835-29fec026.wav",
    DL + "/speech-20261215-182840-c06b936b.wav",
    DL + "/speech-20261215-182844-4d9e3f99.wav",
    DL + "/speech-20261215-182849-dddb7bef.wav",
    DL + "/speech-20261215-182855-58535850.wav",
    DL + "/speech-20261215-182859-90adbe4a.wav",
    DL + "/speech-20261215-182901-66dab1ac.wav",
]

# لكل مشهد: (الملف المصدر, أعلى القص, ارتفاع القص) أو ("icon",) للأيقونة
scenes = [
    (SHOTS + "/main.png", 0, 1920),
    (SHOTS + "/main.png", 4300, 1920),
    (SHOTS + "/main.png", 220, 1920),
    (SHOTS + "/capture.png", 0, None),
    (SHOTS + "/detail.png", 0, 1920),
    (SHOTS + "/settings.png", 0, 1920),
    ("icon", 0, None),
]


def dur(path):
    out = subprocess.check_output([
        "ffprobe", "-v", "error", "-show_entries", "format=duration",
        "-of", "csv=p=0", path]).decode().strip()
    return float(out)


def run(args):
    subprocess.check_call(args)


from PIL import Image

entries = []
padded = []
total = 0.0
for i, (src, top, height) in enumerate(scenes):
    # صورة المشهد 720x1280
    if src == "icon":
        canvas = Image.new("RGB", (720, 1280), (5, 3, 4))
        icon = Image.open("/tmp/icon/icon-1024.png").convert("RGBA").resize((560, 560), Image.LANCZOS)
        canvas.paste(icon, (80, 360), icon)
        img = canvas
    else:
        im = Image.open(src).convert("RGB")
        w, h = im.size
        if height is None:
            im = im.crop((0, top, w, h))
        else:
            im = im.crop((0, top, w, min(h, top + height)))
        w, h = im.size
        scale = 720.0 / w
        im = im.resize((720, max(1, int(h * scale))), Image.LANCZOS)
        canvas = Image.new("RGB", (720, 1280), (5, 3, 4))
        canvas.paste(im, (0, max(0, (1280 - im.size[1]) // 2)))
        img = canvas
    path = "%s/scene%d.png" % (OUT, i + 1)
    img.save(path)
    d = dur(wavs[i]) + 1.0
    entries.append("file '%s'\nduration %.3f\n" % (path, d))
    total += d
    # صوت المشهد + ثانية سكوت
    p = "%s/a%d.wav" % (OUT, i + 1)
    run(["ffmpeg", "-y", "-v", "error", "-i", wavs[i],
         "-af", "apad=pad_dur=1,aresample=44100", "-ar", "44100", "-ac", "2", p])
    padded.append(p)

with open(OUT + "/imgs.txt", "w") as f:
    f.write("".join(entries))
    f.write("file '%s/scene7.png'\n" % OUT)

with open(OUT + "/audio.txt", "w") as f:
    for p in padded:
        f.write("file '%s'\n" % p)

run(["ffmpeg", "-y", "-v", "error", "-f", "concat", "-safe", "0", "-i", OUT + "/audio.txt",
     "-c", "copy", OUT + "/audio_all.wav"])

run(["ffmpeg", "-y", "-v", "error", "-f", "concat", "-safe", "0", "-i", OUT + "/imgs.txt",
     "-i", OUT + "/audio_all.wav",
     "-c:v", "libx264", "-preset", "medium", "-crf", "27", "-pix_fmt", "yuv420p", "-r", "25",
     "-vf", "scale=720:1280:force_original_aspect_ratio=decrease,pad=720:1280:(ow-iw)/2:(oh-ih)/2:color=0x050304",
     "-c:a", "aac", "-b:a", "96k", "-movflags", "+faststart", "-shortest",
     "/downloads/howto-guardcam.mp4"])

size = os.path.getsize("/downloads/howto-guardcam.mp4")
print("duration ~%.1fs size %.2f MB" % (total, size / 1048576.0))
