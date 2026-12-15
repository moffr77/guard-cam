"""يولّد أيقونات التطبيق بمقاساتها + الأيقونة التكيفية (adaptive) من رسمة واحدة."""
import os
import shutil

from PIL import Image, ImageDraw, ImageFilter

S = 1024
RES = os.path.expanduser("~/guardcam/app/src/main/res")


def draw_art(ring=True, circular=True, bleed=False):
    """يرسم الأيقونة. ring=إطار متوهج، circular=قص دائري، bleed=خلفية تملأ المربع كله."""
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if bleed:
        d.rectangle((0, 0, S, S), fill=(9, 4, 5, 255))
    else:
        d.ellipse((0, 0, S - 1, S - 1), fill=(7, 3, 4, 255))

    gl = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    gd.ellipse((S * 0.10, S * 0.06, S * 0.90, S * 0.94), fill=(190, 20, 40, 140))
    gd.ellipse((S * 0.28, S * 0.24, S * 0.72, S * 0.80), fill=(255, 60, 80, 120))
    img = Image.alpha_composite(img, gl.filter(ImageFilter.GaussianBlur(90)))
    d = ImageDraw.Draw(img)

    sh = [(S * 0.50, S * 0.52), (S * 0.78, S * 0.62), (S * 0.86, S * 0.80), (S * 0.88, S * 0.97),
          (S * 0.12, S * 0.97), (S * 0.14, S * 0.80), (S * 0.22, S * 0.62)]
    d.polygon(sh, fill=(14, 7, 9, 255))

    hood = [(S * 0.24, S * 0.60), (S * 0.26, S * 0.30), (S * 0.36, S * 0.13), (S * 0.50, S * 0.07),
            (S * 0.64, S * 0.13), (S * 0.74, S * 0.30), (S * 0.76, S * 0.60)]
    rim = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    rd = ImageDraw.Draw(rim)
    rd.line(hood, fill=(255, 55, 75, 255), width=20, joint="curve")
    img = Image.alpha_composite(img, rim.filter(ImageFilter.GaussianBlur(24)))
    d = ImageDraw.Draw(img)
    d.polygon(hood + [(S * 0.62, S * 0.62), (S * 0.38, S * 0.62)], fill=(17, 8, 10, 255))
    d.line(hood, fill=(255, 110, 130, 225), width=10, joint="curve")

    d.ellipse((S * 0.325, S * 0.235, S * 0.675, S * 0.60), fill=(6, 3, 4, 255))
    eyes = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ed = ImageDraw.Draw(eyes)
    ed.rounded_rectangle((S * 0.385, S * 0.395, S * 0.465, S * 0.435), radius=14, fill=(255, 70, 90, 255))
    ed.rounded_rectangle((S * 0.535, S * 0.395, S * 0.615, S * 0.435), radius=14, fill=(255, 70, 90, 255))
    img = Image.alpha_composite(img, eyes.filter(ImageFilter.GaussianBlur(18)))
    img = Image.alpha_composite(img, eyes)

    d = ImageDraw.Draw(img)
    cx, cy = S * 0.50, S * 0.655
    w, h = S * 0.155, S * 0.175
    shield = [(cx, cy - h * 0.95), (cx + w, cy - h * 0.52), (cx + w, cy + h * 0.08),
              (cx + w * 0.52, cy + h * 0.70), (cx, cy + h * 0.92),
              (cx - w * 0.52, cy + h * 0.70), (cx - w, cy + h * 0.08), (cx - w, cy - h * 0.52)]
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd2 = ImageDraw.Draw(glow)
    gd2.polygon(shield, fill=(255, 50, 70, 200))
    img = Image.alpha_composite(img, glow.filter(ImageFilter.GaussianBlur(22)))
    d = ImageDraw.Draw(img)
    d.polygon(shield, fill=(18, 8, 11, 255), outline=(255, 70, 90, 255), width=13)
    d.ellipse((cx - S * 0.070, cy - S * 0.070, cx + S * 0.070, cy + S * 0.070),
              fill=(8, 4, 5, 255), outline=(255, 90, 110, 255), width=9)
    d.ellipse((cx - S * 0.038, cy - S * 0.038, cx + S * 0.038, cy + S * 0.038),
              fill=(70, 16, 24, 255), outline=(255, 160, 175, 220), width=5)
    d.ellipse((cx - S * 0.016, cy - S * 0.026, cx + S * 0.006, cy - S * 0.002), fill=(255, 205, 215, 240))

    crown = [(S * 0.435, S * 0.115), (S * 0.455, S * 0.055), (S * 0.487, S * 0.098), (S * 0.50, S * 0.045),
             (S * 0.513, S * 0.098), (S * 0.545, S * 0.055), (S * 0.565, S * 0.115)]
    d.polygon(crown, fill=(242, 199, 78, 255))
    d.line(crown, fill=(255, 230, 160, 255), width=6, joint="curve")

    if ring:
        r = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        rd2 = ImageDraw.Draw(r)
        rd2.ellipse((16, 16, S - 17, S - 17), outline=(255, 45, 65, 255), width=24)
        img = Image.alpha_composite(img, r.filter(ImageFilter.GaussianBlur(24)))
        img = Image.alpha_composite(img, r)

    if circular:
        mask = Image.new("L", (S, S), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, S, S), fill=255)
        out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        out.paste(img, (0, 0), mask)
        return out
    return img


def write_sizes(art, name, sizes):
    for folder, px in sizes:
        path = os.path.join(RES, folder)
        os.makedirs(path, exist_ok=True)
        art.resize((px, px), Image.LANCZOS).save(os.path.join(path, name + ".png"))
        print("wrote", folder + "/" + name + ".png", px)


legacy = draw_art(ring=True, circular=True)
round_art = draw_art(ring=True, circular=True)
foreground = draw_art(ring=False, circular=False, bleed=True)

sizes = [("mipmap-mdpi", 48), ("mipmap-hdpi", 72), ("mipmap-xhdpi", 96),
         ("mipmap-xxhdpi", 144), ("mipmap-xxxhdpi", 192)]
write_sizes(legacy, "ic_launcher", sizes)
write_sizes(round_art, "ic_launcher_round", sizes)

# الأيقونة التكيفية: 108dp → 432px في xxxhdpi، والرسمة في النص بحجم 66%
for folder, px in [("drawable-mdpi", 108), ("drawable-hdpi", 162), ("drawable-xhdpi", 216),
                   ("drawable-xxhdpi", 324), ("drawable-xxxhdpi", 432)]:
    path = os.path.join(RES, folder)
    os.makedirs(path, exist_ok=True)
    canvas = Image.new("RGBA", (px, px), (9, 4, 5, 255))
    inner = int(px * 0.74)
    art = foreground.resize((inner, inner), Image.LANCZOS)
    canvas.paste(art, ((px - inner) // 2, (px - inner) // 2), art)
    canvas.save(os.path.join(path, "ic_launcher_foreground.png"))
    print("wrote", folder + "/ic_launcher_foreground.png", px)

legacy.resize((512, 512), Image.LANCZOS).save("/downloads/icon-final-512.png")
print("done")
