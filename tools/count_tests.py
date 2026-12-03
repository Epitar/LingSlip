# -*- coding: utf-8 -*-
import glob, re, pathlib

ws = pathlib.Path(r".")
t = f = e = 0
for p in glob.glob(str(ws / "app/build/test-results/testDebugUnitTest/*.xml")):
    s = pathlib.Path(p).read_text(encoding="utf-8")[:3000]
    m = re.search(r'tests="(\d+)" skipped="(\d+)" failures="(\d+)" errors="(\d+)"', s)
    if m:
        t += int(m.group(1))
        f += int(m.group(3))
        e += int(m.group(4))
print("tests", t, "failures", f, "errors", e)
