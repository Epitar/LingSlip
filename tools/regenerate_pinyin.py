#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""重建内置数据集的拼音字段。

数据来源优先级（与运行期 Polyphone 完全一致）：
1. app/src/main/java/com/lingslip/app/data/Polyphone.kt 中的多字词表 PHRASES；
2. 同一文件的单字强制覆盖 CHAR_OVERRIDES（参→shen、咳→ke 等）；
3. ICU4J（开发期依赖，仅脚本使用）逐字兜底。

输出：重写 assets/catalog 下 herbs.json、patent.json、western.json 的
pinyin / initials（有品牌的再算 brandPinyin），并打印关键校验样例。

用法：
    python tools/regenerate_pinyin.py [--check]
"""
from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CATALOG = os.path.join(ROOT, "app", "src", "main", "assets", "catalog")
POLYPHONE = os.path.join(
    ROOT, "app", "src", "main", "java", "com", "lingslip", "app", "data", "Polyphone.kt"
)
TMP = os.path.join(ROOT, ".tmp")
JAVA = r"C:\Program Files\Java\jdk-17.0.11\bin\java.exe"
ICU_JAR = os.path.join(TMP, "icu4j.jar")
CLASSES = os.path.join(TMP, "pyclasses")

HAN = re.compile(r"[\u3400-\u9fff]")


def load_kotlin_dicts():
    text = open(POLYPHONE, encoding="utf-8").read()
    phrases = {}
    for m in re.finditer(r'"([^"\n]+)"\s+to\s+listOf\(([^)]*)\)', text):
        word = m.group(1)
        tokens = [t.strip().strip('"') for t in m.group(2).split(",") if t.strip()]
        if word and tokens:
            phrases[word] = tokens
    overrides = {}
    for m in re.finditer(r"'([^'])'\s+to\s+\"([a-z]+)\"", text):
        overrides[m.group(1)] = m.group(2)
    if not phrases or not overrides:
        raise SystemExit("无法解析 Polyphone.kt，检查文件结构是否变化")
    return phrases, overrides


def char_map(chars):
    payload = "\n".join(sorted(chars)) + "\n"
    proc = subprocess.run(
        [JAVA, "-cp", ICU_JAR + os.pathsep + CLASSES, "CharPinyin"],
        input=payload.encode("utf-8"),
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        check=True,
    )
    mapping = {}
    for line in proc.stdout.decode("utf-8").splitlines():
        if "\t" in line:
            ch, py = line.split("\t", 1)
            mapping[ch] = py.strip()
    return mapping


def tokenize(text, phrases, overrides, cmap):
    tokens = []
    i = 0
    n = len(text)
    max_len = max(len(p) for p in phrases) if phrases else 1
    while i < n:
        ch = text[i]
        if HAN.match(ch):
            matched = False
            for size in range(min(max_len, n - i), 1, -1):
                piece = text[i : i + size]
                if piece in phrases:
                    tokens.extend(phrases[piece])
                    i += size
                    matched = True
                    break
            if matched:
                continue
            token = overrides.get(ch) or cmap.get(ch, "")
            if token:
                tokens.append(token)
            i += 1
        elif ch.isalnum():
            j = i
            while j < n and text[j].isalnum() and not HAN.match(text[j]):
                j += 1
            tokens.append(re.sub(r"[^a-z0-9]", "", text[i:j].lower()))
            i = j
        else:
            i += 1
    return [t for t in tokens if t]


def compact(tokens):
    return "".join(tokens)


def rebuild(entry, phrases, overrides, cmap, with_brand):
    tokens = tokenize(entry.get("name", ""), phrases, overrides, cmap)
    entry["pinyin"] = " ".join(tokens)
    entry["initials"] = "".join(t[0] for t in tokens if t)
    if with_brand:
        brands = [b.strip() for b in str(entry.get("brands", "")).split(",") if b.strip()]
        parts = []
        for brand in brands:
            parts.append(compact(tokenize(brand, phrases, overrides, cmap)))
        entry["brandPinyin"] = "|".join(p for p in parts if p)
    return entry


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="只校验，不写回文件")
    args = parser.parse_args()

    phrases, overrides = load_kotlin_dicts()
    files = [
        ("herbs.json", False),
        ("patent.json", True),
        ("western.json", True),
    ]

    data = {}
    chars = set()
    for name, with_brand in files:
        path = os.path.join(CATALOG, name)
        entries = json.load(open(path, encoding="utf-8"))
        data[name] = entries
        for entry in entries:
            for field in ("name", "brands"):
                chars.update(HAN.findall(str(entry.get(field, ""))))
    cmap = char_map(chars)

    changed = 0
    for name, with_brand in files:
        for entry in data[name]:
            before = (entry.get("pinyin"), entry.get("initials"), entry.get("brandPinyin"))
            rebuild(entry, phrases, overrides, cmap, with_brand)
            after = (entry.get("pinyin"), entry.get("initials"), entry.get("brandPinyin"))
            if before != after:
                changed += 1

    samples = []
    for name, _ in files:
        for entry in data[name]:
            if any(key in entry.get("name", "") for key in ("参苏丸", "肺力咳", "党参", "白术", "黄柏")):
                samples.append((entry["name"], entry.get("pinyin"), entry.get("initials")))

    print(f"词表 {len(phrases)} 条，单字覆盖 {len(overrides)} 个，字符表 {len(cmap)} 个，变更 {changed} 条")
    for item in samples:
        print("  ", *item)
    if not args.check:
        for name, _ in files:
            with open(os.path.join(CATALOG, name), "w", encoding="utf-8", newline="\n") as fh:
                json.dump(data[name], fh, ensure_ascii=False, indent=1)
                fh.write("\n")
        print("assets 拼音已写回")


if __name__ == "__main__":
    sys.exit(main())
