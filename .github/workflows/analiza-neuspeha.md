---
name: Analiza neuspeha
description: Ko cevovod CI na PR pade, razloži vzrok in predlaga popravek v komentarju k PR.
on:
  workflow_run:
    workflows: ["CI"]
    types: [completed]
    branches: ["demo/**", "us-**", "copilot/**"]   # samo veje PR-jev, ne main
if: ${{ github.event.workflow_run.conclusion == 'failure' && github.event.workflow_run.event == 'pull_request' }}
permissions:
  contents: read
  actions: read
  pull-requests: read
  issues: read
# Model: GitHub Copilot (skrivnost COPILOT_GITHUB_TOKEN). Lahko tudi claude ali codex.
engine: copilot
tools:
  github:
    toolsets: [default, actions]
safe-outputs:
  add-comment:
    max: 1
    target: "*"
timeout-minutes: 15
---

# Analiza neuspeha cevovoda

Cevovod **CI** je padel. Tvoja naloga je, da razvijalcu ali agentu, ki bo pripravil naslednjo revizijo,
natančno poveš, **kaj je šlo narobe in zakaj** - ne da popraviš kodo.

- Zagon cevovoda: ${{ github.event.workflow_run.html_url }} (id `${{ github.event.workflow_run.id }}`)
- Revizija: `${{ github.event.workflow_run.head_sha }}` (ime veje poišči prek orodij GitHub)

## Postopek

1. Poišči pull request, ki pripada tej veji oz. reviziji (`workflow_run.pull_requests` ali iskanje odprtih PR
   po imenu veje). Brez PR-ja ne komentiraj.
2. Poglej, kateri jobi so padli, in preberi njihove dnevnike (le relevantne dele).
3. Če so padli funkcijski testi, na PR-ju preberi zadnji komentar »Izid za agenta« - v njem so
   sporočilo napake, mesto v testu in posnetek zaslona.
4. Datoteke beri **na reviziji `${{ github.event.workflow_run.head_sha }}`** (prek orodij GitHub), ne iz
   delovne mape - ta vsebuje privzeto vejo.
5. Primerjaj s `SPEC.md`: ali je napačna koda ali test? Test popraviti predlagaj samo, če nasprotuje SPEC.md.

## Oblika komentarja (v slovenščini, krajše od 300 besed)

```
## 🔎 Analiza neuspeha · <ime joba>

**Kaj je padlo:** test ali korak in kratko sporočilo
**Pričakovano / dobljeno:** …
**Verjeten vzrok:** `pot/datoteka:vrstica` - razlaga v enem do dveh stavkih
**Predlog popravka:** majhen diff ali natančen opis
**Koda ali test?** … (s sklicem na kriterij iz SPEC.md)
**Zaupanje:** visoko / srednje / nizko
```

Pravila:
- Komentar objavi na pull requestu (številka PR kot cilj komentarja).
- Ne predlagaj izklopa testa, znižanja praga ali sprememb v `.github/` ali `scripts/`.
- Če je vzrok v infrastrukturi (npr. runner, omrežje), to jasno napiši in predlagaj ponovni zagon.
