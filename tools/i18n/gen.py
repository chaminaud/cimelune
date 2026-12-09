"""Génère app/src/main/res/values*/strings.xml à partir de strings.py.

values/        anglais (US), langue par défaut
values-en-rGB/ anglais (UK) : seulement les textes qui diffèrent
values-fr/, values-es/, values-de/
"""
import os
import re
import sys

sys.path.insert(0, os.path.dirname(__file__))
from strings import S  # noqa: E402

RES = os.path.join(os.path.dirname(__file__), "../../app/src/main/res")


def esc(text: str) -> str:
    t = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    t = t.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if t[:1] in ("@", "?"):
        t = "\\" + t
    # Espaces multiples ou en bord : Android les fusionne sauf entre guillemets.
    if "  " in t or t != t.strip():
        t = '"' + t + '"'
    return t


def check_formats(key, texts):
    ref = sorted(set(re.findall(r"%\d\$[sd]", texts[0])))
    for t in texts[1:]:
        got = sorted(set(re.findall(r"%\d\$[sd]", t)))
        if got != ref:
            sys.exit(f"{key}: formats différents {ref} / {got}")
    for t in texts:
        if re.search(r"%(?!\d\$[sd])", t.replace("%%", "")):
            sys.exit(f"{key}: signe % non échappé dans « {t} »")


def write(folder, entries, header):
    os.makedirs(os.path.join(RES, folder), exist_ok=True)
    # La langue par défaut (values/) est l'anglais : lint ne réclame donc pas de dossier values-en.
    root = '<resources xmlns:tools="http://schemas.android.com/tools" tools:locale="en">' if folder == "values" else "<resources>"
    lines = ['<?xml version="1.0" encoding="utf-8"?>', f"<!-- {header} -->", root]
    if folder == "values":
        lines.append('    <string name="app_name" translatable="false">Cimélune</string>')
    for key, text in entries:
        formatted = "" if re.search(r"%\d\$", text) else ' formatted="false"'
        lines.append(f'    <string name="{key}"{formatted}>{esc(text)}</string>')
    lines.append("</resources>")
    with open(os.path.join(RES, folder, "strings.xml"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


keys = set()
for row in S:
    key = row[0]
    if key in keys:
        sys.exit(f"clé en double : {key}")
    keys.add(key)
    check_formats(key, [t for t in row[1:] if t])

note = "Généré par tools/i18n/gen.py depuis tools/i18n/strings.py : ne pas modifier à la main."
write("values", [(r[0], r[2]) for r in S], note)
write("values-en-rGB", [(r[0], r[5]) for r in S if len(r) > 5], note)
write("values-fr", [(r[0], r[1]) for r in S], note)
write("values-es", [(r[0], r[3]) for r in S], note)
write("values-de", [(r[0], r[4]) for r in S], note)
print(f"{len(S)} textes, 5 langues")
