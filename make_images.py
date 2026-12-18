"""Draws the app icon and the TV banner shown in the projector's APPS list."""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

BG = (13, 17, 23)
ACCENT = (88, 140, 255)
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def font(size):
    try:
        return ImageFont.truetype(FONT, size)
    except OSError:
        return ImageFont.load_default()


def centered(draw, box, text, f, fill):
    l, t, r, b = draw.textbbox((0, 0), text, font=f)
    x = box[0] + (box[2] - box[0] - (r - l)) / 2 - l
    y = box[1] + (box[3] - box[1] - (b - t)) / 2 - t
    draw.text((x, y), text, font=f, fill=fill)


def main(out_dir):
    os.makedirs(out_dir, exist_ok=True)

    icon = Image.new("RGBA", (192, 192), (0, 0, 0, 0))
    d = ImageDraw.Draw(icon)
    d.rounded_rectangle((8, 8, 184, 184), radius=40, fill=BG)
    centered(d, (8, 8, 184, 184), "IP", font(84), ACCENT)
    icon.save(os.path.join(out_dir, "icon.png"))

    banner = Image.new("RGB", (320, 180), BG)
    d = ImageDraw.Draw(banner)
    d.rectangle((0, 168, 320, 180), fill=ACCENT)
    centered(d, (0, 30, 320, 100), "Projector IP", font(36), (255, 255, 255))
    centered(d, (0, 100, 320, 150), "for Phone Remote", font(22), (160, 170, 185))
    banner.save(os.path.join(out_dir, "banner.png"))


if __name__ == "__main__":
    main(sys.argv[1])
