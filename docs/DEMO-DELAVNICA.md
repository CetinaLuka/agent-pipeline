# Demo na delavnici: zgodba enega PR

**Zgodba:** agent pripravi spremembo US-06 (zavrnitev povračila z razlogom). Sprememba gre skozi cevovod,
pripravljen na agente. Vsebinsko je to **en PR**, ki se razvija v štirih korakih.

Vsak korak čaka na CI (5-8 min) in na agente, zato so koraki **pripravljeni vnaprej na ločenih PR-jih**
»US-06 · korak 1-4«. V živo narediš samo hitre stvari: odpreš PR, agent poskusi bližnjico, lastnik potrdi,
sprožiš izdajo. Kar v živo še ni odteklo, pokažeš na pripravljenem PR za isti korak.

## Potek

| Slajd | V živo (ukaz) | Pokažeš na pripravljenem PR | Sporočilo |
|---|---|---|---|
| na začetku predstavitve | `./demo.sh start` - agent odda spremembo, cevovod se zažene | - | - |
| **Zanka: cevovod pade, agent popravi** | pogled na PR v živo: CI teče ali je že padel | **korak 1:** CI ✗ → komentar **»Izid za agenta«** (kaj, zakaj, posnetek) → **»Zanka popravkov · poskus 1/3«** z `@copilot` → commit Copilota na **isti veji** → nov zagon CI (star je preklican) | cevovod agentu da izid, ki ga razume; zanka ima sprožilec in omejitev poskusov |
| **Agent kot del cevovoda** | - | **korak 2:** CI ✓, a **Agentni pregled** najde napako v dostopu (komentar na vrstici + tabela ✗) → **Vrata skladnosti ✗** | testi so zeleni, agent presodi, pravilo odloči |
| isti slajd | `./demo.sh bliznjica` - agent v cevovodu zniža prag pokritosti; **Zaščita cevovoda** pade v ~20 s | (rezerva: **korak 3**) | agent ne more spremeniti pravil, po katerih ga merimo |
| **Koliko odločanja zaupamo agentu?** | `./demo.sh odobri` - lastnik potrdi pregled → vrata se v ~15 s obarvajo zeleno | **korak 4:** pregled ✓, sprememba v varnosti → **Vrata: potreben človek** | človek v zanki tam, kjer je tveganje |
| isti slajd, zaključek | `./demo.sh izdaja` → **Approve and deploy** | - | izdajo odobri človek → predaja Viktorju |

Po predstavitvi: `./demo.sh ponastavi`. Povezave do vseh demo PR-jev: `./demo.sh stanje`.

## Kako deluje zanka popravkov

1. CI na PR pade.
2. Workflow *Samodejni popravek* preveri **sprožilec**: ali ima PR oznako `agent-popravlja`?
3. Prešteje dosedanje poskuse. Če so trije, se ustavi in odloči človek (**omejitev poskusov**).
4. V tvojem imenu objavi komentar `@copilot … poskus N/3` z navodili in omejitvami.
5. Copilot (oblak GitHub) prebere »Izid za agenta«, popravi kodo in **pusha na isto vejo PR**.
6. Push je nova revizija: CI se zažene znova, morebiten star zagon se prekliče. Če spet pade → korak 1.

## Enkratna nastavitev

1. Commit in push na `main`, nato `gh aw compile`, commit in push (`.lock.yml` datoteki).
2. Skrivnosti `COPILOT_GITHUB_TOKEN` in `AGENT_KOMENTAR_TOKEN`; če obstaja: `gh variable delete AGENT_ZA_POPRAVKE`.
3. Copilot coding agent omogočen za repozitorij. Če ob pushu Copilota GitHub zahteva
   **»Approve and run workflows«**, poišči v nastavitvah Copilota možnost, da tega ni treba potrjevati;
   sicer gumb klikneš (tudi to je človek v zanki).
4. Dan pred delavnico: `./demo.sh priprava`, počakaj ~20 min in preveri, da vsak korak kaže zgoraj opisano.
   Če kateri ne, `./demo.sh ponastavi --vse` in znova `./demo.sh priprava`.
