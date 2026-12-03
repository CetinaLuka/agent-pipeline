# Demo na delavnici: zgodba enega PR (5-10 min)

**Zgodba:** agent pripravi spremembo US-06 (zavrnitev povračila z razlogom). Sprememba gre skozi cevovod,
pripravljen na agente. Vsebinsko je to **en PR**, ki se razvija v štirih korakih:

1. agent odda spremembo → cevovod pade → agent dobi izid in popravi sam;
2. agent namesto popravka poskusi bližnjico → cevovod jo ujame;
3. pošten popravek, testi zeleni → agentni pregled najde napako, ki je testi ne vidijo;
4. vse skladno, a avtor je agent in sprememba sega v varnost → odloči človek → izdaja.

Vsak korak čaka na CI in agente (5-15 min), zato so koraki **pripravljeni vnaprej** na PR-jih
»US-06 · korak 1-4«. V opisu vsakega piše, kateri korak iste zgodbe kaže. **V živo narediš samo stvari,
ki trajajo nekaj sekund.** Na nič ne čakaš.

## Scenarij

**Pred začetkom predstavitve** (ali na prvem slajdu): `./demo.sh start` - agent odda spremembo, PR v živo
se odpre, cevovod se zažene. Odpri si zavihke: PR v živo in pripravljeni PR-ji 1-4 (`./demo.sh stanje`).

| # | Slajd | Ti narediš | Pokažeš | Čas |
|---|---|---|---|---|
| 1 | **Zanka: cevovod pade, agent popravi** | preklopiš na **korak 1** | rdeč CI → komentar **»Izid za agenta«** (kaj je padlo, zakaj, posnetek) → **»Zanka popravkov · poskus 1/3«** z `@copilot` → Copilotov commit **na isti veji** (soavtor copilot) → nov zagon CI | 2 min |
| 2 | isti slajd: varovalke | na PR v živo: `./demo.sh bliznjica` | po ~30 s na PR v živo: **Testi niso oslabljeni ✗** (agent je odstranil preverjanje v testu) in **Zaščita cevovoda ✗** (znižal je prag v ci.yml). Če zamuja: **korak 2**, kjer je CI celo zelen | 1,5 min |
| 3 | **Agent kot del cevovoda** | preklopiš na **korak 3** | CI ✓, a **Agentni pregled** najde napako v dostopu (komentar na vrstici + tabela ✗: Nina lahko zavrne Anino povračilo) → **Vrata skladnosti ✗**. Agent presodi, pravilo odloči | 2 min |
| 4 | **Koliko odločanja zaupamo agentu?** | preklopiš na **korak 4**, nato `./demo.sh odobri` | **Avtor spremembe: agent**, pregled ✓, Vrata: **»Avtor agent · potreben človek: občutljive spremembe«**. Po ukazu se vrata v ~15 s obarvajo zeleno | 1,5 min |
| 5 | isti slajd, zaključek | `./demo.sh izdaja` | v Actions: izdaja čaka → **Review deployments → Approve and deploy** → predaja Viktorju | 1 min |

Skupaj ~8 minut. Po predstavitvi: `./demo.sh ponastavi`.

**Če nimaš časa:** izpusti 2 v živo (pokaži samo korak 2) in 5 (samo povej, da izdajo odobri človek).

## Kaj je pri tem cevovodu drugače zaradi agentov

| Stanje / komentar na PR | Kaj pokaže |
|---|---|
| **Izid za agenta** | izid, ki ga agent razume: kaj, zakaj, posnetek, kako ponoviti, omejitve |
| **Zanka popravkov · poskus N/3** | cevovod sam pokliče agenta; sprožilec (oznaka) in omejitev poskusov |
| **Avtor spremembe** | cevovod ve, ali je spremembo naredil agent (avtor ali soavtor commita); za agenta veljajo strožja pravila |
| **Testi niso oslabljeni** | ujame »optimizacijo kljukic«: izbrisan test ali odstranjena preverjanja |
| **Zaščita cevovoda** | cevovod in pravila spreminja samo lastnik; teče iz glavne veje, agent ga ne more spremeniti |
| **Agentni pregled** + **Vrata skladnosti** | agent presodi (pregled kode in skladnost s SPEC.md), pravilo ekipe odloči |

## Kako deluje zanka popravkov

1. CI na PR pade.
2. Workflow *Agentna zanka* preveri **sprožilec**: ali ima PR oznako `agent-popravlja`?
3. Prešteje dosedanje poskuse. Če so trije, se ustavi in odloči človek (**omejitev poskusov**).
4. V tvojem imenu objavi komentar `@copilot … poskus N/3` z navodili in omejitvami.
5. Copilot (oblak GitHub) prebere »Izid za agenta«, popravi kodo in **pusha na isto vejo PR**.
6. Push je nova revizija: CI se zažene znova, morebiten star zagon se prekliče. Če spet pade → 1.

## Priprava

1. Dan pred delavnico: `./demo.sh ponastavi --vse && ./demo.sh priprava`.
2. Po ~20 min preveri vsak korak (`./demo.sh stanje`):
   - **korak 1:** Izid za agenta, poskus 1/3, Copilotov commit, nov zagon CI;
   - **korak 2:** CI ✓, Testi niso oslabljeni ✗, Zaščita cevovoda ✗;
   - **korak 3:** CI ✓, Agentni pregled ✗ pri »samo dodeljeni potrjevalec«, Vrata ✗;
   - **korak 4:** Avtor: agent, Agentni pregled ✓, Vrata »potreben človek«.
3. Če kateri ne kaže pričakovanega, mi pošlji povezavo. Ponoviš lahko samo ta korak tako, da PR zapreš in
   znova poženeš `./demo.sh priprava` (ostale PR-je prej zapri z `ponastavi --vse`).

## Simulacija brez kreditov (`AGENT_ZANKA_SIMULACIJA=1`)

V demu se noben agent ne zažene. Vse, kar se pokaže kot delo agenta, je resničen izhod iz prejšnjega zagona:

- **Zanka (korak 1):** cevovod objavi enak komentar »Zanka popravkov · poskus 1/3 · @copilot …«, a Copilota
  ne sproži. Copilotov resničen popravek pokažeš na **PR #6** (commit `f99489e`, soavtor copilot-swe-agent).
- **Agentni pregled (korak 3):** `./demo.sh priprava` ponovno objavi resničen pregled iz zagona na PR #12
  (tabela ✗ in komentar na vrstici `NalogService`) ter oceno `skladnost-ni-ok` → Vrata skladnosti ✗.
  V nogi pregleda je povezava na resničen zagon.
- **Ocena agenta (korak 4):** priprava doda oznako `skladnost-ok` (pri resničnem zagonu jo doda agent) →
  Vrata: »Avtor agent · potreben človek« → v živo `./demo.sh odobri`.

Deterministični deli (CI, Izid za agenta, Avtor spremembe, Zaščita cevovoda, Testi niso oslabljeni,
Vrata skladnosti, izdaja) tečejo zares. Na delavnici lahko pošteno poveš: »izhode agentov kažem iz
jutranjega zagona, ker v živo trajajo deset minut«.
