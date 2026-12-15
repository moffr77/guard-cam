"""يبني فيديو الشرح: زوم على الجزء المشروح + شريط عنوان كبير + صوت مع وقفة بين المشاهد."""
import os
import subprocess
from PIL import Image

OUT = "/tmp/video"
os.makedirs(OUT, exist_ok=True)
SHOTS = "/tmp/shots"
DL = "/downloads"
TITLES = "/tmp/titles"

W, H = 720, 1280
GAP = 0.8

wavs = [
    DL + "/speech-20261215-182835-29fec026.wav",
    DL + "/speech-20261215-182840-c06b936b.wav",
    DL + "/speech-20261215-182844-4d9e3f99.wav",
    DL + "/speech-20261215-182849-dddb7bef.wav",
    DL + "/speech-20261215-182855-58535850.wav",
    DL + "/speech-20261215-182859-90adbe4a.wav",
    DL + "/speech-20261215-182901-66dab1ac.wav",
]

scenes = [
    (SHOTS + "/main.png", 135, 100, 810, 1440),
    (SHOTS + "/main.png", 135, 1180, 810, 1440),
    (SHOTS + "/main.png", 135, 4400, 810, 1440),
    (SHOTS + "/capture.png", 135, 200, 810, 1440),
    (SHOTS + "/detail.png", 135, 0, 810, 1440),
    (SHOTS + "/settings.png", 135, 860, 810, 1440),
    ("icon", 0, 0, 0, 0),
]


def dur(path):
    out = subprocess.check_output(["ffprobe", "-v", "error", "-show_entries",
                                   "format=duration", "-of", "csv=p=0", path]).decode().strip()
    return float(out)


def run(args):
    subprocess.check_call(args)


def cover(im, w, h):
    iw, ih = im.size
    scale = max(w / float(iw), h / float(ih))
    im = im.resize((max(1, int(iw * scale)), max(1, int(ih * scale))), Image.LANCZOS)
    left = (im.size[0] - w) // 2
    top = (im.size[1] - h) // 2
    return im.crop((left, top, left + w, top + h))


entries, padded, total = [], [], 0.0
for i, (src, x, y, cw, ch) in enumerate(scenes):
    if src == "icon":
        canvas = Image.new("RGB", (W, H), (5, 3, 4))
        icon = Image.open("/tmp/icon/icon-1024.png").convert("RGBA").resize((620, 620), Image.LANCZOS)
        canvas.paste(icon, ((W - 620) // 2, 280), icon)
    else:
        im = Image.open(src).convert("RGB")
        iw, ih = im.size
        box = (max(0, x), max(0, y), min(iw, x + cw), min(ih, y + ch))
        canvas = cover(im.crop(box), W, H)

    title = Image.open("%s/t%d.png" % (TITLES, i + 1)).convert("RGBA")
    canvas = canvas.convert("RGBA")
    solid = Image.new("RGBA", (W, title.size[1]), (5, 5, 6, 255))
    canvas.alpha_composite(solid, (0, 0))
    canvas.alpha_composite(title, (0, 0))
    canvas.convert("RGB").save("%s/scene%d.png" % (OUT, i + 1))

    d = dur(wavs[i]) + GAP
    entries.append("file '%s/scene%d.png'\nduration %.3f\n" % (OUT, i + 1, d))
    total += d

    p = "%s/a%d.wav" % (OUT, i + 1)
    run(["ffmpeg", "-y", "-v", "error", "-i", wavs[i],
         "-af", "apad=pad_dur=%.2f,aresample=44100" % GAP, "-ar", "44100", "-ac", "2", p])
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
     "-c:v", "libx264", "-preset", "medium", "-crf", "25", "-pix_fmt", "yuv420p", "-r", "25",
     "-vf", "scale=720:1280", "-c:a", "aac", "-b:a", "96k",
     "-movflags", "+faststart", "-shortest", "/downloads/howto-guardcam.mp4"])

size = os.path.getsize("/downloads/howto-guardcam.mp4")
print("duration ~%.1fs size %.2f MB" % (total, size / 1048576.0))
