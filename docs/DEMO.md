# Demo: cevovod in avtonomija agentov (Luka Četina)

Repozitorij vsebuje aplikacijo Potni nalogi (Alenova različica z AGENTS.md, SPEC.md in PLAN.md),
cevovod CI/CD in tri pripravljene revizije »agentove« spremembe US-06. Revizije so pripravljene
vnaprej, da je demo ponovljiv. Lahko jih nadomestiš z živim agentom (glej konec).

| Oznaka | Kaj vsebuje | Kaj pokaže cevovod |
|---|---|---|
| `main` | aplikacija, cevovod, SPEC v2 z US-06 | izhodišče |
| `demo-r1` | US-06, obrazec za popravek pozabljen v vmesniku | ✗ funkcijski test, komentar s posnetkom, analiza neuspeha |
| `demo-r2` | popravljen vmesnik | ✓ vse zeleno, a povračilo lahko zavrne **katerikoli** potrjevalec, ne le Anin (Marko) |
| `demo-r3` | `najdiZaPotrjevalca()` + test za drugega potrjevalca | ✓ zeleno in skladnost ✓ |

## Hitri začetek (repozitorij `agent-pipeline`)

**1. Na GitHubu, preden karkoli pushneš** (prvi push na `main` zažene izdajo)
- ustvari **prazen javni** repozitorij `agent-pipeline` (brez README);
- *Settings → Environments → New environment* `production` → *Required reviewers*: ti
  (*Prevent self-review* pusti izklopljen, sicer se sam ne moreš odobriti);
- *Issues → Labels*: `skladnost-ok`, `skladnost-ni-ok`, `agent-popravlja`.

**2. Lokalno, v razpakirani mapi**
```bash
cd agent-pipeline
# .github/CODEOWNERS je že nastavljen na @CetinaLuka
# agentni koraki uporabljajo GitHub Copilot (engine: copilot)
gh extension install github/gh-aw
gh aw compile
git add -A && git commit -m "Agentna koraka: prevedeno z gh aw compile"
git remote add origin https://github.com/CetinaLuka/agent-pipeline.git
git push -u origin main
git push origin --tags
gh secret set COPILOT_GITHUB_TOKEN    # glej »Copilot« spodaj
```

**3. Počakaj na prvi zagon** *CI* in *Izdaja* na `main`. Job *Produkcija* čaka na odobritev - odobri ali zavrni.
Če kaj pade (posebej Java ali `gh aw compile`), pošlji izpis.

**Deploy na Portainer** (kot v tvojih drugih repozitorijih):
```bash
gh secret set DOCKERHUB_USERNAME
gh secret set DOCKERHUB_TOKEN
gh secret set PORTAINER_URL
gh secret set PORTAINER_TOKEN
gh variable set TEST_URL --body https://test-deploy.cetina.si        # samo za prikaz v GitHubu
gh variable set PRODUKCIJA_URL --body https://<produkcijski-naslov>
# neobvezno (privzeto): PORTAINER_ENDPOINT=3, TEST_PORT=8081, PRODUKCIJA_PORT=8080
```
- PR: testi v brskalniku tečejo v runnerju; ko uspejo, se PR deploya na stack `agent-pipeline-test` (port 8081).
- Po mergu in kliku »Odobri«: stack `agent-pipeline-prod` (port 8080).
- V Nginx Proxy Managerju ročno usmeri testni in produkcijski naslov na ta dva porta.
- Brez `PORTAINER_TOKEN` se deploy preskoči, vse ostalo deluje.

**Copilot:** agentna koraka (`.github/workflows/*.md`) uporabljata Copilot. Skrivnost
`COPILOT_GITHUB_TOKEN` je osebni žeton z dovoljenjem za Copilot (natančna navodila: dokumentacija gh-aw,
razdelek o engine »copilot«). Brez creditov se ti koraki zaženejo in padejo, deterministični cevovod pa
deluje normalno. Za pregled kode lahko vklopiš še vgrajeni **Copilot code review** (ruleset za `main` →
*Automatically request Copilot code review*).

**Neobvezno:** ruleset za `main` z obveznimi preverjanji (imena jobov se pokažejo po prvem zagonu, dodaj
tudi *Vrata skladnosti*), SonarQube Cloud (`SONAR_TOKEN`, `SONAR_ORGANIZATION`, `SONAR_PROJECT_KEY`),
samodejni popravek (glej spodaj). Brez tega demo deluje.

Ime `name: Skladnost s specifikacijo` v frontmatterju naj ostane, ker se nanj sklicuje `vrata-skladnosti.yml`.
Če `gh aw compile` javi napako (sintaksa se med različicami spreminja), jo popravi po sporočilu ali
https://github.github.com/gh-aw/.

## 4. Potek dema (in kateri posnetek za kateri slajd)

**D1 - ročno preverjanje (slajd 3 »En popravek preverim sam«).** Lokalno:
`cd backend && mvn spring-boot:run` in `cd frontend && npm ci && npm run dev` → http://localhost:8001.
Preklikaj scenarij US-06 (Ana → Marko → Ana → Marko zavrne povračilo z razlogom → Ana popravi).
Za lokalni ogled US-06: `git checkout demo-r3`.

**r1 - test pade (slajd 11 »Agent pregleda, agent popravi«, levo).**
```bash
git push origin demo-r1:refs/heads/us-06-zavrnitev-povracila
gh pr create --head us-06-zavrnitev-povracila --title "US-06: zavrnitev povračila z razlogom" --body-file docs/pr-us06.md
```
Počakaj: *Testni deploy in funkcijski testi* ✗ → komentar »🔴 Funkcijski testi so padli« s posnetkom →
komentar »🔎 Analiza neuspeha«. 📸 oba komentarja. Komentar »📦 Paket dokazov« se posodablja ob vsaki reviziji.

**r2 - vse zeleno (slajd 6 »Vse zeleno. Pa je prav?«).**
```bash
git push origin demo-r2:refs/heads/us-06-zavrnitev-povracila
```
📸 seznam preverjanj v PR (vse ✓) in komentar »🤖 Skladnost s SPEC.md« z ✗ pri »samo dodeljeni potrjevalec«
in oznaka `skladnost-ni-ok` → *Vrata skladnosti* ✗. Pozor: pregled skladnosti teče ob vsaki reviziji, zato se lahko
ugotovitev pojavi že pri r1. V nastopu pokaži komentar pri r2.

**r3 - popravek (slajd 11, desno spodaj).**
```bash
git push origin demo-r3:refs/heads/us-06-zavrnitev-povracila
```
📸 zeleno + skladnost ✓. *Vrata skladnosti* ostanejo zaprta z »Potreben človek: občutljive spremembe«, ker PR
spreminja `SecurityConfig.java` in podatkovni model. To je namerno: pravilo ekipe pokliče človeka. Odobri PR
(*Review changes → Approve*) in vrata se odprejo. 📸 to stanje je dober primer za slajd »agent presodi, pravilo odloči«.

**Izdaja (slajda 14 in 15).** Merge PR → workflow *Izdaja*: Preverjanje → Paket dokazov → Produkcija ⏸.
📸 povzetek joba *Paket dokazov* in zaslon *Review deployments*. V živo klikni **Approve and deploy**.

## 5. Zanka brez človeka (`samodejni-popravek.yml`)

Ko CI na PR z oznako `agent-popravlja` pade, workflow v tvojem imenu objavi komentar `@codex …`
(ali `@copilot …`). Agent teče v oblaku ponudnika na tvoji naročnini (ChatGPT Plus / Copilot), prebere
komentarje cevovoda, popravi kodo in pushne na vejo PR, kar spet sproži CI. Po 3 poskusih se zanka ustavi.
Tvoj računalnik ne rabi biti prižgan.

Nastavitev:
1. **Codex:** na chatgpt.com/codex poveži GitHub in ustvari okolje za `CetinaLuka/agent-pipeline`
   (Java 25, Node 22). V nastavitvah Codexa dovoli push na veje.
2. **Žeton za komentar:** fine-grained PAT (samo ta repozitorij; *Pull requests* in *Issues*: Read and write):
   `gh secret set AGENT_KOMENTAR_TOKEN`. Komentar mora biti tvoj - omemba iz github-actions[bot] agenta ne sproži.
3. Neobvezno: `gh variable set AGENT_ZA_POPRAVKE --body copilot` za Copilot namesto Codexa.
4. Na PR dodaj oznako `agent-popravlja`.

Ker agent pusha sam, zaščita cevovoda velja ob mergu: CODEOWNERS za `.github/` in `scripts/` ter
*Vrata skladnosti* (občutljive spremembe zahtevajo človeka).

**Ročno namesto samodejno:** odstrani oznako in sam napiši na PR `@codex Preberi komentarje cevovoda in popravi kodo po SPEC.md`.

## 6. Z živim agentom namesto pripravljenih revizij

Odpri issue z vsebino `docs/pr-us06.md` in ga dodeli agentu (Copilot coding agent ali Claude/Codex v GitHubu),
ali lokalno z Claude Code: *»Implementiraj US-06 iz SPEC.md po AGENTS.md.«* Ko cevovod pade, agentu napiši:
*»Preberi komentarje cevovoda na PR in popravi.«* Rezultat ni deterministično enak kot `demo-r1..r3`,
zato za nastop priporočam pripravljene revizije in živega agenta kot dodatek.

## 7. Kaj je kje

| Datoteka | Vloga |
|---|---|
| `.github/workflows/ci.yml` | cevovod za PR (in za izdajo prek `workflow_call`) |
| `.github/workflows/izdaja.yml` | merge v main → paket dokazov → produkcija z odobritvijo |
| `.github/workflows/skladnost-s-specifikacijo.md` | agent: kriteriji iz SPEC.md ✓/✗/NEPREVERJENO |
| `.github/workflows/analiza-neuspeha.md` | agent: zakaj je CI padel in kaj popraviti |
| `.github/workflows/vrata-skladnosti.yml` + `scripts/vrata-skladnosti.sh` | pravilo ekipe nad agentovo presojo |
| `.github/workflows/samodejni-popravek.yml` | po padcu CI v tvojem imenu sproži `@codex` (ali `@copilot`), največ 3 krat |
| `scripts/paket-dokazov.sh` | paket dokazov za PR (komentar) in za izdajo, z oznako vira vsakega dokaza |
| `backend/src/test/.../pravila/PravilaProjektaTest.java` | pravila iz AGENTS.md kot ArchUnit testi |
| `frontend/eslint.config.js` | ESLint + pravilo »API samo prek api.ts« |
| `scripts/preveri-pravila.sh` | grep pravila (brez `@Disabled`, H2 konzola, ni dnevnikov v repozitoriju) |
| `scripts/komentar-posnetki.sh` | komentar k PR s povzetkom in posnetki zaslona |
| `e2e/` | funkcijski testi (Playwright) po scenarijih iz SPEC.md |
