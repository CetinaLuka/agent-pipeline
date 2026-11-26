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

## 1. Nov repozitorij

```bash
unzip potni-nalogi-demo.zip && cd potni-nalogi
gh repo create potni-nalogi-demo --public --source . --remote origin   # ali --private (glej opombo)
git push -u origin main
git push origin --tags
```

> **Opomba o planu:** na planih Free, Pro in Team so *obvezni odobritelji* okolja na voljo samo v
> **javnih** repozitorijih. Za zasebni repozitorij potrebuješ Enterprise (ali organizacijski plan, ki to podpira).

Prvi push na `main` sproži workflow **Izdaja**. Ker okolje `production` še ni zaščiteno, ga v koraku 2
nastavi, preden se zažene job *Produkcija* (ali ga ob prvem zagonu prekliči).

## 2. Nastavitve repozitorija

1. **Settings → Environments → New environment `production`**
   - *Required reviewers*: ti in/ali kolega
   - *Prevent self-review*: vklopi **samo**, če merge naredi nekdo drug kot tisti, ki odobri (sicer se sam ne moreš odobriti)
   - *Deployment branches and tags*: `main`
   - (neobvezno) skrivnost `DEPLOY_HOOK_URL` - npr. Render/Railway »deploy hook«; brez nje se slika samo objavi v GHCR
2. Okolje `test` se ustvari samo ob prvem zagonu CI.
3. **Oznake** (Issues → Labels): `skladnost-ok`, `skladnost-ni-ok`, `agent-popravlja`.
4. **`.github/CODEOWNERS`**: zamenjaj `@LASTNIK` s svojim uporabniškim imenom.
5. **Settings → Rules → Rulesets → New branch ruleset** za `main`:
   *Require a pull request* (+ *Require review from Code Owners*), *Require status checks*: `Lint in pravila (AGENTS.md)`,
   `Enotski testi`, `Pokritost testov (JaCoCo)`, `Kakovost kode (SonarQube)`, `Gradnja`,
   `Testni deploy in funkcijski testi` in **`Vrata skladnosti`** (commit status, ki ga nastavi `vrata-skladnosti.yml`).
   Ker so to nastavitve repozitorija, jih agent s spremembo datoteke v PR ne more izklopiti.
6. **SonarQube Cloud (neobvezno):** na sonarcloud.io uvozi repozitorij (za javne je brezplačno), izklopi
   *Automatic Analysis*, nato v GitHubu nastavi skrivnost `SONAR_TOKEN` in spremenljivki `SONAR_ORGANIZATION`
   ter `SONAR_PROJECT_KEY`. Brez žetona se job uspešno preskoči.

## 3. Agentna koraka (GitHub Agentic Workflows)

```bash
gh extension install github/gh-aw
```

Izberi model v obeh datotekah `.github/workflows/*.md` (vrstica `engine:`) in nastavi skrivnost:

| engine | skrivnost |
|---|---|
| `copilot` (privzeto) | `COPILOT_GITHUB_TOKEN` (osebni žeton z dovoljenjem za Copilot) |
| `claude` | `ANTHROPIC_API_KEY` |
| `codex` | `OPENAI_API_KEY` |

```bash
gh secret set ANTHROPIC_API_KEY        # primer za claude
gh aw compile                          # ustvari *.lock.yml poleg *.md
git add .github/workflows && git commit -m "Agentna koraka (gh-aw)" && git push
```

Ime `name: Skladnost s specifikacijo` v frontmatterju mora ostati, ker se nanj sklicuje `vrata-skladnosti.yml`
(`workflow_run`). Po `gh aw compile` preveri, da se v `.lock.yml` workflow imenuje enako.

Če `gh aw compile` javi napako (sintaksa se med različicami spreminja), jo popravi po sporočilu -
najpogosteje pri `workflow_run` (npr. dodaj `branches:`) ali `add-comment.target`. Pomoč: `gh aw compile --help`
in https://github.github.com/gh-aw/.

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

## 5. Zanka brez človeka (eksperimentalno, `samodejni-popravek.yml`)

Skrivnosti: `ANTHROPIC_API_KEY` in `AGENT_PUSH_TOKEN` (fine-grained PAT ali GitHub App z *Contents: write* samo za ta
repozitorij; push z `GITHUB_TOKEN` ne bi sprožil novega CI). Na PR dodaj oznako `agent-popravlja`. Ko CI pade, agent
prebere komentarje, popravi kodo, korak pred pushem zavrne spremembe v `.github/` in `scripts/`, push sproži CI.
Po 3 poskusih se zanka ustavi in odstrani oznako. Za Codex uporabi `openai/codex-action` po istem vzorcu.
Preveri vhode akcije v dokumentaciji `anthropics/claude-code-action` (v1), ker se lahko spremenijo.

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
| `.github/workflows/samodejni-popravek.yml` | eksperimentalno: agent popravi po padcu CI, z varovalkami |
| `scripts/paket-dokazov.sh` | paket dokazov za PR (komentar) in za izdajo, z oznako vira vsakega dokaza |
| `backend/src/test/.../pravila/PravilaProjektaTest.java` | pravila iz AGENTS.md kot ArchUnit testi |
| `frontend/eslint.config.js` | ESLint + pravilo »API samo prek api.ts« |
| `scripts/preveri-pravila.sh` | grep pravila (brez `@Disabled`, H2 konzola, ni dnevnikov v repozitoriju) |
| `scripts/komentar-posnetki.sh` | komentar k PR s povzetkom in posnetki zaslona |
| `e2e/` | funkcijski testi (Playwright) po scenarijih iz SPEC.md |
