#!/usr/bin/env python3
"""Generate June-style, bilingual F-Droid screenshots for LingoTranslate.

Usage:
    python tools/generate_fdroid_screenshots.py --out docs/screenshots/fdroid \
        --screenshots home=path/home.png study=path/study.png settings=path/settings.png

Outputs:
    docs/screenshots/fdroid/zh/{home,study,settings}.png
    docs/screenshots/fdroid/en/{home,study,settings}.png

The home image uses a special layout: more copy in the upper half and the lower
half of the phone covered by a feature panel. Backgrounds use app-matching
blue / teal / purple gradients instead of a neutral grey.
"""

from __future__ import annotations

import argparse
import math
from pathlib import Path
from typing import Iterable

from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H = 1080, 1920
PHONE_W = 720
PHONE_H = 1360
CORNER = 96
BEZEL = 12
FONT_BOLD = "C:/Windows/Fonts/msyhbd.ttc"
FONT_REGULAR = "C:/Windows/Fonts/msyh.ttc"
COVERED_NAMES = {"home"}

# App-matching palettes: deep blue/lavender, teal/blue, purple/indigo.
THEMES = {
    "home": {
        "top": (18, 58, 96),
        "bottom": (44, 26, 74),
        "glow": (150, 170, 255, 58),
        "accent": (169, 184, 245),
    },
    "study": {
        "top": (10, 58, 66),
        "bottom": (14, 32, 64),
        "glow": (96, 214, 206, 52),
        "accent": (126, 214, 210),
    },
    "settings": {
        "top": (38, 24, 66),
        "bottom": (10, 24, 48),
        "glow": (158, 118, 240, 52),
        "accent": (186, 158, 240),
    },
}
DEFAULT_THEME = THEMES["home"]

COPY = {
    "zh": {
        "home": {
            "headline": "随身翻译与备考助手",
            "subtitle": "离线词典、百度翻译与生词复习，一款应用全部搞定。",
            "extra": "翻译、查词、复习，连贯完成。",
            "bullets": [
                "离线词典与短语，开箱即用",
                "在线单词自动补充音标、释义与例句",
                "生词本 + 卡片复习，一站式备考",
            ],
        },
        "study": {
            "headline": "复习，少一点阻力",
            "subtitle": "生词本、卡片复习与四选一测验，集中在一页。",
            "extra": "掌握度、收藏与错词，随时筛选。",
            "bullets": [],
        },
        "settings": {
            "headline": "按你的方式设置",
            "subtitle": "三级菜单、WebDAV 同步与 AMOLED 纯黑背景。",
            "extra": "外观、翻译、数据，分门别类。",
            "bullets": [],
        },
    },
    "en": {
        "home": {
            "headline": "Translate with rich details",
            "subtitle": "Offline dictionary, Baidu translation and vocabulary review in one app.",
            "extra": "Translate, look up and review without switching tools.",
            "bullets": [
                "Offline dictionary and phrasebook",
                "Rich online senses for single words",
                "Vocabulary and flashcards in one place",
            ],
        },
        "study": {
            "headline": "Review with less friction",
            "subtitle": "Vocabulary, flashcards and four-choice quizzes in one place.",
            "extra": "Filter by mastery, favorites and wrong answers.",
            "bullets": [],
        },
        "settings": {
            "headline": "Tune it your way",
            "subtitle": "Three-level settings, WebDAV sync and AMOLED black.",
            "extra": "Appearance, translation and data, neatly grouped.",
            "bullets": [],
        },
    },
}


def font(path: str, size: int) -> ImageFont.FreeTypeFont:
    try:
        return ImageFont.truetype(path, size)
    except OSError:
        return ImageFont.load_default()


def wrap_lines(draw: ImageDraw.ImageDraw, text: str, fnt: ImageFont.FreeTypeFont, max_width: int) -> list[str]:
    lines: list[str] = []
    for paragraph in text.split("\n"):
        tokens = paragraph.split() if " " in paragraph else list(paragraph)
        current = ""
        for token in tokens:
            candidate = token if not current else f"{current} {token}" if " " in paragraph else current + token
            if draw.textlength(candidate, font=fnt) <= max_width:
                current = candidate
            else:
                if current:
                    lines.append(current)
                current = token
        lines.append(current)
    return lines


def centered_text(
    draw: ImageDraw.ImageDraw,
    text: str,
    y: int,
    fnt: ImageFont.FreeTypeFont,
    fill: tuple[int, int, int],
    max_width: int = W - 120,
) -> int:
    lines = wrap_lines(draw, text, fnt, max_width)
    line_height = fnt.size + 16
    for index, line in enumerate(lines):
        width = draw.textlength(line, font=fnt)
        draw.text(((W - width) / 2, y + index * line_height), line, font=fnt, fill=fill)
    return len(lines) * line_height


def left_text(
    draw: ImageDraw.ImageDraw,
    text: str,
    x: int,
    y: int,
    fnt: ImageFont.FreeTypeFont,
    fill: tuple[int, int, int],
    max_width: int,
    line_gap: int = 12,
) -> int:
    lines = wrap_lines(draw, text, fnt, max_width)
    for index, line in enumerate(lines):
        draw.text((x, y + index * (fnt.size + line_gap)), line, font=fnt, fill=fill)
    return len(lines) * (fnt.size + line_gap)


def gradient_background(theme: dict) -> Image.Image:
    top = theme["top"]
    bottom = theme["bottom"]
    image = Image.new("RGB", (W, H))
    px = image.load()
    for y in range(H):
        t = y / max(H - 1, 1)
        t = t * t * (3 - 2 * t)
        r = round(top[0] + (bottom[0] - top[0]) * t)
        g = round(top[1] + (bottom[1] - top[1]) * t)
        b = round(top[2] + (bottom[2] - top[2]) * t)
        for x in range(W):
            px[x, y] = (r, g, b)
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((170, 300, 910, 1360), fill=theme["glow"])
    glow = glow.filter(ImageFilter.GaussianBlur(130))
    return Image.alpha_composite(image.convert("RGBA"), glow).convert("RGB")


def rounded_mask(size: tuple[int, int], radius: int) -> Image.Image:
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=255)
    return mask


def cover_crop(image: Image.Image, size: tuple[int, int]) -> Image.Image:
    target_w, target_h = size
    src = image.convert("RGB")
    scale = max(target_w / src.width, target_h / src.height)
    new_w = math.ceil(src.width * scale)
    new_h = math.ceil(src.height * scale)
    src = src.resize((new_w, new_h), Image.Resampling.LANCZOS)
    left = (new_w - target_w) // 2
    top = (new_h - target_h) // 2
    return src.crop((left, top, left + target_w, top + target_h))


def placeholder_screen(name: str) -> Image.Image:
    image = Image.new("RGB", (720, 1360), (18, 18, 22))
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((40, 40, 680, 1320), radius=48, fill=(28, 28, 34))
    headline = "REAL APP SCREENSHOT"
    fnt = font(FONT_BOLD, 40)
    draw.text(((720 - draw.textlength(headline, font=fnt)) / 2, 620), headline, font=fnt, fill=(180, 180, 190))
    sub = name.upper()
    sf = font(FONT_REGULAR, 30)
    draw.text(((720 - draw.textlength(sub, font=sf)) / 2, 690), sub, font=sf, fill=(120, 120, 132))
    return image


def draw_phone(canvas: Image.Image, screenshot: Image.Image, top_y: int) -> None:
    x = (W - PHONE_W) // 2
    bezel = Image.new("RGBA", (PHONE_W + 24, PHONE_H + 24), (0, 0, 0, 0))
    ImageDraw.Draw(bezel).rounded_rectangle(
        (0, 0, PHONE_W + 23, PHONE_H + 23), radius=CORNER + 8, fill=(32, 32, 36, 255)
    )
    shadow = Image.new("RGBA", bezel.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (0, 0, PHONE_W + 23, PHONE_H + 23), radius=CORNER + 8, fill=(0, 0, 0, 70)
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(60))
    canvas.paste(shadow, (x - 12, top_y + 10), shadow)
    canvas.paste(bezel, (x - 12, top_y - 12), bezel)
    screen_size = (PHONE_W - BEZEL * 2, PHONE_H - BEZEL * 2)
    screen = cover_crop(screenshot, screen_size)
    canvas.paste(screen, (x + BEZEL, top_y + BEZEL), rounded_mask(screen_size, CORNER - BEZEL))


def draw_feature_panel(canvas: Image.Image, theme: dict, bullets: list[str]) -> None:
    if not bullets:
        return
    panel = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    pd = ImageDraw.Draw(panel)
    base = theme["bottom"]
    pd.rounded_rectangle(
        (80, 1180, 1000, 1860), radius=56, fill=(base[0], base[1], base[2], 245)
    )
    canvas.paste(panel, (0, 0), panel)
    draw = ImageDraw.Draw(canvas)
    draw.rounded_rectangle((80, 1180, 1000, 1860), radius=56, outline=(255, 255, 255, 26), width=2)
    y = 1260
    accent = theme["accent"]
    for bullet in bullets:
        draw.ellipse((132, y + 14, 152, y + 34), fill=accent)
        left_text(draw, bullet, 184, y, font(FONT_REGULAR, 34), (232, 232, 238), 740, line_gap=8)
        y += 190


def render(name: str, screenshot: Image.Image, lang: str, out: Path) -> None:
    theme = THEMES.get(name, DEFAULT_THEME)
    copy = COPY.get(lang, COPY["en"]).get(name, COPY["en"]["home"])
    canvas = gradient_background(theme)
    draw = ImageDraw.Draw(canvas)

    covered = name in COVERED_NAMES
    if covered:
        y = 120
        y += centered_text(draw, copy["headline"], y, font(FONT_BOLD, 62), (250, 250, 252))
        y += 16
        y += centered_text(draw, copy["subtitle"], y, font(FONT_REGULAR, 32), (190, 190, 200))
        y += 12
        centered_text(draw, copy.get("extra", ""), y, font(FONT_REGULAR, 28), (150, 150, 164))
        top_y = 520
    else:
        y = 150
        y += centered_text(draw, copy["headline"], y, font(FONT_BOLD, 66), (250, 250, 252))
        y += 18
        y += centered_text(draw, copy["subtitle"], y, font(FONT_REGULAR, 34), (190, 190, 200))
        centered_text(draw, copy.get("extra", ""), y + 10, font(FONT_REGULAR, 28), (150, 150, 164))
        top_y = 470

    draw_phone(canvas, screenshot, top_y)
    if covered:
        draw_feature_panel(canvas, theme, copy.get("bullets", []))

    draw = ImageDraw.Draw(canvas)
    draw.text((W / 2 - 170, 1870), "LingoTranslate · 灵译", font=font(FONT_REGULAR, 30), fill=(140, 140, 152))

    out.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out, "PNG", optimize=True)
    print(f"wrote {out}")


def parse_pairs(values: Iterable[str]) -> dict[str, str]:
    parsed: dict[str, str] = {}
    for value in values:
        if "=" not in value:
            raise argparse.ArgumentTypeError(f"expected name=value, got: {value}")
        key, val = value.split("=", 1)
        parsed[key.strip()] = val.strip().strip('"').strip("'")
    return parsed


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, default=Path("docs/screenshots/fdroid"))
    parser.add_argument("--screenshots", nargs="*", default=[], help="name=path pairs")
    parser.add_argument("--langs", nargs="*", default=["zh", "en"], help="languages to generate")
    parser.add_argument("--demo", action="store_true", help="generate placeholder previews")
    args = parser.parse_args()

    screenshots = parse_pairs(args.screenshots)
    names = ["home", "study", "settings"] if args.demo else list(screenshots.keys())
    if not names:
        parser.error("provide --screenshots name=path or use --demo")

    for lang in args.langs:
        for name in names:
            if args.demo:
                screenshot = placeholder_screen(name)
            else:
                path = Path(screenshots[name]).expanduser()
                if not path.is_file():
                    raise SystemExit(f"screenshot not found: {path}")
                screenshot = Image.open(path)
            render(name, screenshot, lang, args.out / lang / f"{name}.png")


if __name__ == "__main__":
    main()
