# -*- coding: utf-8 -*-
"""把 GenPinyin 的输出合并回 assets JSON：pinyin / initials / brandPinyin。"""
import json, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "catalog"

rows = {}
for line in (ROOT / ".tmp" / "med_pinyin_out.tsv").read_text(encoding="utf-8").splitlines():
    cols = line.split("\t")
    if len(cols) < 5:
        continue
    name, space, compact, initials, brand_part = cols[0], cols[1], cols[2], cols[3], cols[4]
    brand_py = {}
    for item in brand_part.split("|"):
        if ":" in item:
            b, p = item.split(":", 1)
            brand_py[b.strip()] = p.strip()
    rows[name] = (space, initials, brand_py)

for fname in ("western.json", "patent.json"):
    path = ASSETS / fname
    data = json.loads(path.read_text(encoding="utf-8"))
    for row in data:
        space, initials, brand_py = rows.get(row["name"], ("", "", {}))
        row["pinyin"] = space
        row["initials"] = initials
        brands = [b.strip() for b in row.get("brands", "").replace("，", ",").split(",") if b.strip()]
        row["brands"] = ",".join(brands)
        row["brandPinyin"] = "|".join(brand_py.get(b, "") for b in brands) if brands else ""
    path.write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")
    filled = sum(1 for r in data if r.get("pinyin"))
    print(fname, len(data), "pinyin", filled)
