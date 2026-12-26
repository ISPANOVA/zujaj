#!/usr/bin/env python3
"""Copies the Android sources into kmp/shared/build/gen/kotlin for the iOS build.

One app, one source: the Kotlin under app/src/main/java is used as it is. Files under kmp/shared/src/overrides replace
the ones that only make sense on Android; the few edits below adapt the rest. An edit whose text is no longer found
stops the build, so a change on the Android side can't be lost silently."""
import json, os, re, shutil, sys
from pathlib import Path
import xml.etree.ElementTree as ET

HERE = Path(__file__).resolve().parent
APP = HERE.parent / "app/src/main"
SRC = APP / "java"
OUT = HERE / "kmp/shared/build/gen/kotlin"
OVER = HERE / "kmp/shared/src/overrides"
P = "com/smrh/zujaj/"
EXCLUDE = {P + x for x in ["widget/Providers.kt", "widget/ClockService.kt", "widget/LaunchTrampoline.kt", "widget/Oem.kt", "widget/Slots.kt", "wall/WallService.kt", "security/AdBlock.kt"]}

def cut(s, a, b, new=""):
    i = s.find(a); j = s.find(b, i + 1) if b else len(s)
    if i < 0 or j < 0: sys.exit(f"sync.py: can't find {a[:60]!r} … {b and b[:60]!r}")
    return s[:i] + new + s[j:]

def rep(s, a, b, n=None):
    if a not in s: sys.exit(f"sync.py: can't find {a[:90]!r}")
    return s.replace(a, b) if n is None else s.replace(a, b, n)

sys.path.insert(0, str(HERE))
from edits import EDITS  # path → list of functions

def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    if not path.exists() or path.read_text("utf-8") != text: path.write_text(text, "utf-8")

def common(s):
    add = ["import zcompat.*"]
    if "@Volatile" in s and "import kotlin.concurrent.Volatile" not in s: add.append("import kotlin.concurrent.Volatile")
    if "Dispatchers.IO" in s and "import kotlinx.coroutines.IO\n" not in s: add.append("import kotlinx.coroutines.IO")
    s = re.sub(r"kotlinx\.coroutines\.Dispatchers\.IO", "Dispatchers.IO", s) if "Dispatchers.IO" in s else s
    if "Dispatchers.IO" in s and "import kotlinx.coroutines.Dispatchers\n" not in s: add.append("import kotlinx.coroutines.Dispatchers")
    return re.sub(r"^(package [^\n]+\n)", lambda m: m.group(1) + "\n" + "\n".join(add) + "\n", s, count=1, flags=re.M)

def sources():
    keep = set()
    for f in sorted(SRC.rglob("*.kt")):
        rel = f.relative_to(SRC).as_posix()
        if rel in EXCLUDE or (OVER / rel).exists(): continue
        s = f.read_text("utf-8")
        for e in EDITS.get(rel, []): s = e(s)
        write(OUT / rel, common(s)); keep.add(rel)
    for rel in EDITS:
        if rel.startswith("gen:"):
            s = EDITS[rel][0]((SRC / EDITS[rel][1]).read_text("utf-8")); write(OUT / rel[4:], common(s)); keep.add(rel[4:])
    return keep

A = "{http://schemas.android.com/apk/res/android}"
def color(c): c = c.lstrip("#"); return "0x" + ("FF" + c if len(c) == 6 else c)
def vector(name, f):
    r = ET.parse(f).getroot(); g = lambda e, k, d="0": e.get(A + k, d)
    num = lambda v: str(float(re.sub(r"[a-z]+$", "", v))) + "f"
    o = [f'    val {name}: ImageVector by lazy {{ ImageVector.Builder("{name}", {num(g(r,"width"))}.dp, {num(g(r,"height"))}.dp, {num(g(r,"viewportWidth"))}, {num(g(r,"viewportHeight"))}).apply {{']
    def walk(e):
        for c in e:
            if c.tag == "group":
                o.append(f'        addGroup("", {num(g(c,"rotation"))}, {num(g(c,"pivotX"))}, {num(g(c,"pivotY"))}, {num(g(c,"scaleX","1"))}, {num(g(c,"scaleY","1"))}, {num(g(c,"translateX"))}, {num(g(c,"translateY"))})'); walk(c); o.append("        clearGroup()")
            elif c.tag == "path":
                fill = f'SolidColor(Color({color(g(c,"fillColor"))}))' if c.get(A + "fillColor") else "null"
                st = f'SolidColor(Color({color(g(c,"strokeColor"))}))' if c.get(A + "strokeColor") else "null"
                cap = "StrokeCap.Round" if g(c, "strokeLineCap", "") == "round" else "StrokeCap.Butt"; jo = "StrokeJoin.Round" if g(c, "strokeLineJoin", "") == "round" else "StrokeJoin.Miter"
                o.append(f'        addPath(addPathNodes("{g(c,"pathData","")}"), fill = {fill}, stroke = {st}, strokeLineWidth = {num(g(c,"strokeWidth"))}, strokeLineCap = {cap}, strokeLineJoin = {jo})')
            else: sys.exit(f"sync.py: <{c.tag}> in {f}")
    walk(r); o.append("    }.build() }"); return "\n".join(o)

def resources():
    fonts = sorted(x.stem for x in (APP / "res/font").glob("*.ttf"))
    vec = sorted(x.stem for x in (APP / "res/drawable").glob("*.xml") if x.stem.startswith("v_spin") or x.stem in ("ic_fg", "ic_mono", "ic_fg_white", "ic_fg_dark"))
    strings, colors = {}, {}
    for f in sorted((APP / "res/values").glob("*.xml")):
        for e in ET.parse(f).getroot():
            if e.tag == "string": strings[e.get("name")] = (e.text or "")
            if e.tag == "color" and (e.text or "").startswith("#"): colors[e.get("name")] = e.text
    q = lambda s: json.dumps(s, ensure_ascii=False).replace("$", "\\$")
    o = ["package com.smrh.zujaj", "", "import androidx.compose.ui.graphics.*", "import androidx.compose.ui.graphics.vector.ImageVector", "import androidx.compose.ui.graphics.vector.addPathNodes", "import androidx.compose.ui.unit.dp", "", "object R {"]
    for kind, base, names in (("font", 1000, fonts), ("drawable", 2000, vec), ("string", 3000, sorted(strings)), ("color", 4000, sorted(colors))):
        o.append(f"    object {kind} {{ " + "; ".join(f"const val {n} = {base+i}" for i, n in enumerate(names)) + " }")
    o.append("    val fonts = mapOf(" + ", ".join(f"font.{n} to \"{n}\"" for n in fonts) + ")")
    o.append("    val strings = mapOf(" + ", ".join(f"string.{n} to {q(strings[n])}" for n in sorted(strings)) + ")")
    o.append("    val colors: Map<Int, Long> = mapOf(" + ", ".join(f"color.{n} to {color(colors[n])}L" for n in sorted(colors)) + ")")
    o.append("    fun vector(id: Int): ImageVector = when (id) { " + "; ".join(f"drawable.{n} -> Vectors.{n}" for n in vec) + "; else -> error(\"no picture $id\") }")
    o += ["}", "object Vectors {"] + [vector(n, APP / f"res/drawable/{n}.xml") for n in vec] + ["}"]
    gradle = (HERE.parent / "app/build.gradle.kts").read_text()
    code = re.search(r"versionCode\s*=\s*(\d+)", gradle).group(1); ver = re.search(r'versionName\s*=\s*"([^"]+)"', gradle).group(1)
    o.append(f'object BuildConfig {{ const val DEBUG = false; const val VERSION_CODE = {code}; const val VERSION_NAME = "{ver}" }}')
    write(OUT / (P + "R.kt"), "\n".join(o) + "\n")
    # fonts and translations travel as plain files
    z = HERE / "zassets"
    for d, files in (("font", (APP / "res/font").glob("*.ttf")), ("i18n", (APP / "assets/i18n").glob("*.json")), ("thumbs", (HERE / "thumbs").glob("*.jpg"))):
        (z / d).mkdir(parents=True, exist_ok=True)
        for f in files:
            t = z / d / f.name
            if not t.exists() or t.stat().st_size != f.stat().st_size or t.read_bytes() != f.read_bytes(): shutil.copyfile(f, t)

if __name__ == "__main__":
    keep = sources(); resources(); keep.add(P + "R.kt")
    for f in list(OUT.rglob("*.kt")):
        if f.relative_to(OUT).as_posix() not in keep: f.unlink()
