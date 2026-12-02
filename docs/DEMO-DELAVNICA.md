# Demo na delavnici (≈ 4-5 min, štirje ukazi)

Zgodba: isti PR (US-06, zavrnitev povračila), ki ga pripravi agent, gre skozi cevovod, pripravljen na agente.
Vse se kaže na **vnaprej pripravljenih PR-jih**. Ukazi v živo so dodatek: če kaj zamuja, pokažeš pripravljen primer.

## Potek po slajdih

| Slajd | Ukaz | Kaj pokažeš | Pripravljen PR |
|---|---|---|---|
| pred začetkom | `./demo.sh zanka` | nov PR z napako in oznako `agent-popravlja`; zanka teče med predavanjem | - |
| **Zanka: cevovod pade, agent popravi** (~1,5 min) | - | rdeč CI → komentar **»Izid za agenta«** (kaj, zakaj, posnetek) → komentar **»Zanka popravkov · poskus 1/3«** z `@copilot` → commit Copilota → zelen CI | `[Primer] Zanka popravkov` |
| **Agent kot del cevovoda** (~1,5 min) | - | testi zeleni, **Agentni pregled** najde napako v dostopu (komentar na vrstici + tabela ✗) → *Vrata skladnosti* ✗. Drugi PR: skladno, a spremembe v varnosti → **»Potreben človek«** | `[Primer] Agentni pregled: …` (2 PR) |
| isti slajd (~30 s) | `./demo.sh zascita` | »agent« v cevovodu zniža prag pokritosti → CI je zelen, **Zaščita cevovoda** pa pade v ~20 s | `Popravek cevovoda: prag pokritosti 50 %` |
| **Koliko odločanja zaupamo agentu?** (~30 s) | `./demo.sh izdaja` | čakajoča izdaja → **Approve and deploy** → predaja Viktorju | - |

Po predstavitvi: `./demo.sh ponastavi` (zapre PR-je iz žive predstavitve). `./demo.sh stanje` izpiše povezave.

## Enkratna nastavitev

1. **Commit in push** sprememb na `main`.
2. **Agentna tokova:** `gh aw compile` (ustvari `agentni-pregled.lock.yml` in `analiza-neuspeha.lock.yml`),
   commit in push. Skrivnost `COPILOT_GITHUB_TOKEN` mora biti nastavljena.
3. **Zanka s Copilotom:**
   - skrivnost `AGENT_KOMENTAR_TOKEN` (tvoj fine-grained PAT: *Pull requests* in *Issues*: Read and write);
   - če si prej nastavil Codex: `gh variable delete AGENT_ZA_POPRAVKE`;
   - Copilot coding agent mora biti omogočen za repozitorij (nastavitve Copilota na računu);
   - **pozor:** ko Copilot pushne, GitHub workflowov ne zažene samodejno - v PR se pojavi gumb
     **»Approve and run workflows«**. Če ga v nastavitvah repozitorija (Copilot → coding agent) lahko
     izklopiš, ga izklopi; sicer ga v demu klikneš (to je tudi lep primer človeka v zanki).
4. **Ruleset za `main`** (Settings → Rules): obvezna preverjanja `Zaščita cevovoda`, `Vrata skladnosti` in
   CI jobi; »Require review from Code Owners«.
5. **Dan pred delavnico:** `./demo.sh priprava`, počakaj 15-20 minut in preglej štiri PR-je.
   Če kateri ne pokaže pričakovanega, ga zapri (`./demo.sh ponastavi --vse`) in zaženi znova.

## Kaj mora pokazati vsak pripravljen PR

- **Zanka popravkov** (`demo-r1`): CI ✗ pri funkcijskih testih, »Izid za agenta« s posnetkom, »poskus 1/3«,
  commit Copilota, nov CI ✓.
- **Agentni pregled: testi zeleni, napaka v dostopu** (`demo-r2`): CI ✓, Agentni pregled ✗ pri
  »zavrne lahko samo dodeljeni potrjevalec«, komentar na vrstici v `NalogService`, Vrata skladnosti ✗.
- **Agentni pregled: skladno, potreben človek** (`demo-r3`): CI ✓, Agentni pregled ✓,
  Vrata skladnosti ✗ »Potreben človek: občutljive spremembe«.
- **Prag pokritosti 50 %**: CI ✓ (prag je znižan!), Zaščita cevovoda ✗.
