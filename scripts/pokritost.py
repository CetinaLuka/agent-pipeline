#!/usr/bin/env python3
"""Prag pokritosti (JaCoCo). Uporaba: pokritost.py <jacoco.xml> <prag v %>"""
import sys
import xml.etree.ElementTree as ET

pot, prag = sys.argv[1], float(sys.argv[2])
koren = ET.parse(pot).getroot()
stevci = {c.get("type"): c for c in koren.findall("counter")}


def odstotek(vrsta):
    c = stevci[vrsta]
    pokrito, zgreseno = int(c.get("covered")), int(c.get("missed"))
    return 100.0 * pokrito / max(1, pokrito + zgreseno)


vrstice, veje = odstotek("LINE"), odstotek("BRANCH")
ok = vrstice >= prag
print(f"### Kakovost: pokritost vrstic {vrstice:.1f} % (prag {prag:.0f} %), vej {veje:.1f} %")
print("\n" + ("✓ Prag je dosežen." if ok else "✗ **Pokritost je pod pragom.** Dodaj teste za nove kriterije iz SPEC.md."))
sys.exit(0 if ok else 1)
