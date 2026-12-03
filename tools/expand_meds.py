# -*- coding: utf-8 -*-
"""为西药/中成药补商品名并生成拼音输入表（阶段二：数据与搜索）。"""
import json, re, sys, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "catalog"

# 只收录可核实的常见商品名；无法确认的保持为空，不编造。
BRANDS = {
    "氨甲环酸": ["妥塞敏"],
    "地塞米松": ["氟美松"],
    "泼尼松": ["强的松"],
    "依折麦布": ["益适纯"],
    "硝苯地平": ["心痛定"],
    "曲美他嗪": ["万爽力"],
    "辅酶Q10": ["能气朗"],
    "头孢地尼": ["全泽复"],
    "头孢氨苄": ["先锋四号"],
    "头孢唑林钠": ["先锋五号"],
    "奥硝唑": ["圣诺安"],
    "替硝唑": ["服净"],
    "环丙沙星": ["悉复欢"],
    "甲硝唑": ["灭滴灵"],
    "磷霉素": ["复美欣"],
    "米诺环素": ["美满霉素"],
    "氯雷他定糖浆": ["开瑞坦"],
    "地氯雷他定": ["恩理思"],
    "呋塞米": ["速尿"],
    "氢氯噻嗪": ["双氢克尿噻"],
    "螺内酯": ["安体舒通"],
    "硫糖铝": ["胃溃宁"],
    "聚乙二醇4000散": ["福松"],
    "伊托必利": ["为力苏"],
    "复方消化酶": ["达吉"],
    "水飞蓟宾": ["水林佳"],
    "雷尼替丁": ["善胃得"],
    "维A酸乳膏": ["迪维"],
    "左氧氟沙星滴眼液": ["可乐必妥"],
    "佐匹克隆": ["忆梦返"],
    "加巴喷丁": ["派汀"],
    "吡拉西坦": ["脑复康"],
    "地西泮": ["安定"],
    "奥拉西坦": ["欧兰同"],
    "氟桂利嗪": ["西比灵"],
    "艾司唑仑": ["舒乐安定"],
    "维生素AD": ["伊可新"],
    "吲哚美辛": ["消炎痛"],
    "培哚普利": ["雅施达"],
    "培哚普利叔丁胺": ["雅施达"],
    "左旋氨氯地平": ["施慧达"],
    "卡维地洛": ["达利全"],
    "托拉塞米": ["特苏尼"],
    "依那普利": ["悦宁定"],
    "柳氮磺胺吡啶": ["维柳芬"],
    "柳氮磺吡啶": ["维柳芬"],
    "阿昔洛韦": ["舒维疗"],
    "更昔洛韦": ["赛美维"],
    "氟伐他汀": ["来适可"],
    "普伐他汀": ["普拉固"],
    "氯硝西泮": ["氯硝安定"],
    "阿普唑仑": ["佳静安定"],
    "劳拉西泮": ["罗拉"],
    "奥卡西平": ["曲莱"],
    "拉莫三嗪": ["利必通"],
    "托吡酯": ["妥泰"],
    "乙哌立松": ["妙纳"],
    "甲钴胺片": ["弥可保"],
}

def load(name):
    with open(ASSETS / name, encoding="utf-8") as f:
        return json.load(f)

def merge_brands(row):
    extra = BRANDS.get(row["name"], [])
    if not extra:
        return row.get("brands", "")
    cur = [b.strip() for b in re.split(r"[,，]", row.get("brands", "")) if b.strip()]
    for brand in extra:
        if brand not in cur:
            cur.append(brand)
    return ",".join(cur)

def main():
    western = load("western.json")
    patent = load("patent.json")
    for row in western:
        row["brands"] = merge_brands(row)
    with open(ASSETS / "western.json", "w", encoding="utf-8") as f:
        json.dump(western, f, ensure_ascii=False, indent=1)
    lines = []
    for row in western:
        lines.append("western\t" + row["name"] + "\t" + row.get("brands", ""))
    for row in patent:
        lines.append("patent\t" + row["name"] + "\t" + row.get("brands", ""))
    (ROOT / ".tmp" / "med_pinyin_in.tsv").write_text("\n".join(lines), encoding="utf-8")
    with_brand = sum(1 for r in western if r.get("brands"))
    print("western", len(western), "with_brands", with_brand,
          "coverage", round(with_brand * 100.0 / len(western), 1))
    print("patent", len(patent))

if __name__ == "__main__":
    main()
