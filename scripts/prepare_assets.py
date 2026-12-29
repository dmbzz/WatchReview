import argparse
import json
import os
import re
import shutil
from html import unescape
from fontTools import subset
from fontTools.ttLib import TTFont

DEFAULT_SRC_JSON = os.environ.get("WATCH_SRC_JSON", os.path.join(".", "input", "default-ee-exam.json"))
DEFAULT_SRC_DIAGRAMS = os.environ.get("WATCH_SRC_DIAGRAMS", os.path.join(".", "input", "diagrams"))
DEFAULT_SRC_FONT = os.environ.get("WATCH_SRC_FONT", r"C:\Windows\Fonts\arialuni.ttf")

SRC_JSON = DEFAULT_SRC_JSON
SRC_DIAGRAMS = DEFAULT_SRC_DIAGRAMS
SRC_FONT = DEFAULT_SRC_FONT

OUT_ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "app", "src", "main", "assets")
OUT_BANKS = os.path.join(OUT_ROOT, "banks")
OUT_DIAGRAMS = os.path.join(OUT_ROOT, "diagrams")
OUT_FONTS = os.path.join(OUT_ROOT, "fonts")


def strip_html(html: str) -> str:
    if not html:
        return ""
    s = re.sub(r"<br\s*/?>", " ", html, flags=re.IGNORECASE)
    s = re.sub(r"<u[^>]*>.*?</u>", " ___ ", s, flags=re.IGNORECASE | re.DOTALL)
    s = re.sub(r"<[^>]+>", "", s)
    s = unescape(s)
    s = re.sub(r"\s+", " ", s).strip()
    return s


def map_category(orig_type: str) -> str:
    t = (orig_type or "").lower()
    if t == "choice":
        return "choice"
    if t == "fill":
        return "fill"
    if t == "judge":
        return "judge"
    # draw and calc both belong under 简答题
    return "short"


def prepare_bank():
    os.makedirs(OUT_BANKS, exist_ok=True)
    with open(SRC_JSON, "r", encoding="utf-8") as f:
        src = json.load(f)

    raw_qs = src.get("questions", [])
    seen_numbers = {}
    for q in raw_qs:
        n = q.get("number")
        seen_numbers[n] = seen_numbers.get(n, 0) + 1

    num_occurrence = {}
    normalized = []
    counts = {"choice": 0, "fill": 0, "judge": 0, "short": 0}

    for q in raw_qs:
        qid = q.get("id", "")
        num = q.get("number", 0)
        if seen_numbers.get(num, 0) > 1:
            num_occurrence[num] = num_occurrence.get(num, 0) + 1
            display_num = f"Q{num}({num_occurrence[num]})"
        else:
            display_num = f"Q{num}"

        orig_type = q.get("type", "")
        cat = map_category(orig_type)
        counts[cat] += 1

        stem_html = q.get("stemHtml", "") or ""
        options = []
        opt_texts = []
        for opt in q.get("options", []) or []:
            ok = opt.get("key", "")
            oh = opt.get("html", "")
            options.append({"key": ok, "html": oh})
            opt_texts.append(f"{ok}. {strip_html(oh)}")

        ref_ans = q.get("referenceAnswer", "") or ""
        ref_steps = q.get("referenceSteps", "") or ""
        if cat == "short" and ref_steps:
            ref_ans = ref_steps
        kps = q.get("knowledgePoints", []) or []

        diagram_url = q.get("diagramUrl") or ""
        diagram_asset = None
        if diagram_url:
            fname = os.path.basename(diagram_url)
            if os.path.exists(os.path.join(SRC_DIAGRAMS, fname)):
                diagram_asset = f"diagrams/{fname}"

        plain_parts = [
            qid,
            display_num,
            str(num),
            strip_html(stem_html),
            " ".join(opt_texts),
            " ".join(kps),
            strip_html(ref_ans),
        ]
        plain_search = " ".join(p for p in plain_parts if p).lower()

        normalized.append({
            "id": qid,
            "number": num,
            "displayNumber": display_num,
            "category": cat,
            "originalType": orig_type,
            "section": q.get("section", ""),
            "blanksCount": q.get("blanksCount", 0),
            "stemHtml": stem_html,
            "plainPreview": strip_html(stem_html),
            "plainSearchText": plain_search,
            "options": options,
            "referenceAnswer": ref_ans,
            "referenceSteps": ref_steps,
            "knowledgePoints": kps,
            "diagramAsset": diagram_asset,
        })

    out_obj = {
        "subjectId": "ee",
        "subjectName": "电子电工",
        "description": src.get("title", "电工电子期末复习题库"),
        "categories": [
            {"id": "choice", "name": "选择题", "count": counts["choice"]},
            {"id": "fill", "name": "填空题", "count": counts["fill"]},
            {"id": "judge", "name": "判断正误题", "count": counts["judge"]},
            {"id": "short", "name": "简答题", "count": counts["short"]},
        ],
        "questions": normalized,
    }

    out_path = os.path.join(OUT_BANKS, "ee_exam.json")
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(out_obj, f, ensure_ascii=False, separators=(",", ":"))
    print(f"Wrote {out_path} ({os.path.getsize(out_path)//1024} KB), total={len(normalized)}, counts={counts}")
    return src


def prepare_diagrams():
    os.makedirs(OUT_DIAGRAMS, exist_ok=True)
    copied = 0
    for name in sorted(os.listdir(SRC_DIAGRAMS)):
        if name.lower().endswith(".png"):
            shutil.copy2(os.path.join(SRC_DIAGRAMS, name), os.path.join(OUT_DIAGRAMS, name))
            copied += 1
    print(f"Copied {copied} diagrams to {OUT_DIAGRAMS}")


def prepare_math_font(src_data):
    os.makedirs(OUT_FONTS, exist_ok=True)
    out_font = os.path.join(OUT_FONTS, "math_symbols.ttf")

    # Collect all non-ASCII non-CJK symbols from the question bank
    all_text = json.dumps(src_data.get("questions", []), ensure_ascii=False)
    specials = sorted(set(
        ch for ch in all_text
        if ord(ch) > 127
        and not ("\u4e00" <= ch <= "\u9fff")
        and ch not in "，。、；：？！（）【】《》“”‘’—…·"
    ))

    extra_symbols = (
        "°²³×·±÷≤≥≠≈≡∞∑∏√∠∥⊥⇒⇔∈∉ΔΣΩαβγδεθλμπρσφω′″"
        "⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻₀₁₂₃₄₅₆₇₈₉①②③④⑤⑥⑦⑧⑨⑩△✓✗／～İ−"
    )
    ascii_chars = "".join(chr(c) for c in range(0x20, 0x7F))
    combining_chars = "\u0305\u0307"
    target_chars = sorted(set(ascii_chars + "".join(specials) + extra_symbols + combining_chars))

    options = subset.Options()
    options.flavor = None
    options.layout_features = ["*"]
    options.name_IDs = [0, 1, 2, 3, 4, 5, 6]
    options.notdef_outline = True
    options.recommended_glyphs = True

    font = subset.load_font(SRC_FONT, options)
    subsetter = subset.Subsetter(options=options)
    subsetter.populate(unicodes=[ord(c) for c in target_chars])
    subsetter.subset(font)
    subset.save_font(font, out_font, options)

    # Verify coverage of all 40 bank special symbols
    check = TTFont(out_font)
    cmap = check.getBestCmap() or {}
    missing = [c for c in specials if ord(c) not in cmap]
    print(f"Wrote {out_font} ({os.path.getsize(out_font)//1024} KB), glyphs={len(check.getGlyphOrder())}, missing_from_bank={missing}")
    if missing:
        raise RuntimeError(f"Missing glyphs in subset font: {missing}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Prepare WatchReview bank JSON, diagrams, and subsetted math font.")
    parser.add_argument("--src-json", default=DEFAULT_SRC_JSON, help="Path to source question bank JSON")
    parser.add_argument("--src-diagrams", default=DEFAULT_SRC_DIAGRAMS, help="Directory containing source diagram PNGs")
    parser.add_argument("--src-font", default=DEFAULT_SRC_FONT, help="Path to full Unicode source font (e.g. arialuni.ttf)")
    args = parser.parse_args()
    SRC_JSON = args.src_json
    SRC_DIAGRAMS = args.src_diagrams
    SRC_FONT = args.src_font

    src_data = prepare_bank()
    prepare_diagrams()
    prepare_math_font(src_data)
