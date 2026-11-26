#!/usr/bin/env python3
"""Povzetek JUnit/Surefire poročil v markdownu (za GITHUB_STEP_SUMMARY in komentar k PR).
Uporaba: povzetek-testov.py <mapa s TEST-*.xml> <naslov>"""
import glob
import sys
import xml.etree.ElementTree as ET

mapa, naslov = sys.argv[1], sys.argv[2]
skupaj = napake = preskoceni = 0
padli = []
for f in sorted(glob.glob(f"{mapa}/TEST-*.xml")):
    koren = ET.parse(f).getroot()
    for tc in koren.iter("testcase"):
        skupaj += 1
        ime = f"{tc.get('classname', '').split('.')[-1]}.{tc.get('name')}"
        if tc.find("skipped") is not None:
            preskoceni += 1
        for vrsta in ("failure", "error"):
            el = tc.find(vrsta)
            if el is not None:
                napake += 1
                sporocilo = (el.get("message") or el.text or "").strip().splitlines()[:6]
                padli.append((ime, sporocilo))
uspesni = skupaj - napake - preskoceni
print(f"### {naslov}: {uspesni}/{skupaj} uspešnih" + (f", {preskoceni} preskočenih" if preskoceni else ""))
if skupaj == 0:
    print("\n**Noben test se ni izvedel.** To je napaka cevovoda, ne uspeh.")
for ime, sporocilo in padli:
    print(f"\n#### ✗ `{ime}`\n```text")
    print("\n".join(sporocilo))
    print("```")
sys.exit(1 if napake or skupaj == 0 else 0)
