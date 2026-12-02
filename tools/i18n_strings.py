#!/usr/bin/env python3
"""Lista los textos de la app (pares ruso → inglés del código) que faltan en una tabla de traducción.

Uso:  python3 -I tools/i18n_strings.py [es]          -> textos que faltan en assets/i18n/es.json
      python3 -I tools/i18n_strings.py es --json     -> los mismos, como JSON {inglés: ""} para traducir
      python3 -I tools/i18n_strings.py es --unused   -> entradas de la tabla que ya no usa el código

La app escribe cada texto como un par («ruso», «inglés»): tr(), trf(), enums con (ru, en) y helpers
propios. Cualquier par de literales seguidos donde el primero tiene cirílico y el segundo no, se
toma como texto traducible. Las cadenas con plantillas ${...} se ignoran (no son claves fijas).
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "main", "java")
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets", "i18n")
CYR = re.compile(r"[А-Яа-яЁё]")


def tokens(text):
    """Literales de cadena de Kotlin (con su valor real), y los signos que importan: ( ) , +"""
    i, n = 0, len(text)
    while i < n:
        c = text[i]
        if text.startswith("//", i):
            j = text.find("\n", i)
            i = n if j < 0 else j
            continue
        if text.startswith("/*", i):
            j = text.find("*/", i + 2)
            i = n if j < 0 else j + 2
            continue
        if text.startswith('"""', i):
            j = text.find('"""', i + 3)
            j = n if j < 0 else j
            raw = text[i + 3:j]
            yield ("str", raw, "${" in raw or re.search(r"\$[A-Za-z_]", raw) is not None)
            i = j + 3
            continue
        if c == '"':
            i += 1
            out, templ = [], False
            while i < n and text[i] != '"':
                ch = text[i]
                if ch == "\\":
                    e = text[i + 1]
                    if e == "u":
                        out.append(chr(int(text[i + 2:i + 6], 16)))
                        i += 6
                        continue
                    out.append({"n": "\n", "t": "\t", "r": "\r", "b": "\b", '"': '"', "'": "'", "\\": "\\", "$": "$"}.get(e, e))
                    i += 2
                    continue
                if ch == "$" and i + 1 < n and (text[i + 1] == "{" or text[i + 1].isalpha() or text[i + 1] == "_"):
                    templ = True
                    if text[i + 1] == "{":
                        depth, i = 1, i + 2
                        while i < n and depth:
                            depth += {"{": 1, "}": -1}.get(text[i], 0)
                            i += 1
                        continue
                out.append(ch)
                i += 1
            yield ("str", "".join(out), templ)
            i += 1
            continue
        if c == "'":
            j = i + 1
            while j < n and text[j] != "'":
                j += 2 if text[j] == "\\" else 1
            i = j + 1
            continue
        if c in "(),+":
            yield (c, None, False)
        elif c.isalpha() or c == "_":
            j = i
            while j < n and (text[j].isalnum() or text[j] == "_"):
                j += 1
            yield ("id", text[i:j], False)
            i = j
            continue
        elif not c.isspace():
            yield ("x", None, False)
        i += 1


def pairs(text):
    """(ruso, inglés) de cada par de expresiones de cadena seguidas: «a» + «b», «c» + «d»."""
    toks = list(tokens(text))
    i = 0
    found = []

    def strexpr(k):
        parts, templ = [], False
        if k >= len(toks) or toks[k][0] != "str":
            return None, k
        while True:
            parts.append(toks[k][1]); templ |= toks[k][2]
            if k + 2 < len(toks) and toks[k + 1][0] == "+" and toks[k + 2][0] == "str":
                k += 2
                continue
            return ("".join(parts), templ), k + 1

    # Listas de palabras clave (botones del Reloj, acciones de llamada en varios idiomas…) no se muestran
    collections = {"listOf", "setOf", "arrayOf", "mutableListOf", "mutableSetOf", "hashSetOf", "sequenceOf", "mapOf", "Regex"}
    stack = []
    while i < len(toks):
        if toks[i][0] == "(":
            stack.append(toks[i - 1][1] if i > 0 and toks[i - 1][0] == "id" else None)
        elif toks[i][0] == ")" and stack:
            stack.pop()
        if toks[i][0] in "(," and not (stack and stack[-1] in collections):
            a, j = strexpr(i + 1)
            if a and j < len(toks) and toks[j][0] == ",":
                b, k = strexpr(j + 1)
                explicit = toks[i][0] == "(" and i > 0 and toks[i - 1][0] == "id" and toks[i - 1][1] in ("tr", "trf")
                if b and k < len(toks) and toks[k][0] in ",)" and (explicit or CYR.search(a[0]) and not CYR.search(b[0])):
                    if not a[1] and not b[1] and b[0].strip():
                        found.append(b[0])
        i += 1
    return found


def all_strings():
    keys = {}
    for base, _, files in os.walk(SRC):
        for f in files:
            if f.endswith(".kt"):
                path = os.path.join(base, f)
                for en in pairs(open(path, encoding="utf-8").read()):
                    keys.setdefault(en, os.path.relpath(path, ROOT))
    return keys


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    lang = args[0] if args else "es"
    table = json.load(open(os.path.join(ASSETS, f"{lang}.json"), encoding="utf-8"))
    used = all_strings()
    if "--unused" in sys.argv:
        for k in sorted(set(table) - set(used)):
            print(k)
        return
    missing = {k: v for k, v in used.items() if k not in table}
    if "--json" in sys.argv:
        print(json.dumps({k: "" for k in sorted(missing)}, ensure_ascii=False, indent=1))
    else:
        for k, where in sorted(missing.items(), key=lambda kv: kv[1]):
            print(f"{where}: {k!r}")
        print(f"\n{len(used)} textos en el código, {len(missing)} faltan en {lang}.json", file=sys.stderr)


if __name__ == "__main__":
    main()
