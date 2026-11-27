# AGENTS.md

Navodila za razvoj aplikacije za upravljanje potnih nalogov. Veljajo za vsako spremembo v projektu.

## Tehnologije in različice

- **Backend:** Java 25, Maven, Spring Boot 3.5.x (Spring Web, Spring Data JPA, Spring Security, Bean Validation).
- **Podatkovna baza:** H2 v datoteki (npr. `./data/potni-nalogi`), da se podatki ohranijo po ponovnem zagonu. Spletna konzola H2 mora biti izklopljena (`spring.h2.console.enabled=false`).
- **Frontend:** React 19, TypeScript, Vite.

## Struktura projekta

- `backend/` - Spring Boot aplikacija (`pom.xml`, izvorna koda, testi).
- `frontend/` - React + TypeScript + Vite aplikacija (`package.json`, `tsconfig.json`, izvorna koda).
- `e2e/` - funkcijski testi v brskalniku (Playwright) po scenarijih iz `SPEC.md`.
- `.github/workflows/`, `scripts/` - cevovod CI/CD in njegove skripte (**ne spreminjaj**, glej *Prepovedi*).
- `README.md` - navodila za gradnjo in zagon iz čistega stanja ter seznam testnih uporabnikov z e-pošto in geslom.
- `PLAN.md` - delovni načrt za trenutno nalogo.

## Način dela (`PLAN.md`)

1. Pred pisanjem kode ustvari `PLAN.md` v korenu projekta.
2. V `PLAN.md` zapiši kratek, oštevilčen seznam konkretnih korakov s potrditvenimi polji (`- [ ]`), ki pokrijejo: podatkovni model in varnost, backend API, avtomatizirane teste, frontend ter končno preverjanje v živo.
3. Korakom sledi in jih sproti odkljukaj (`- [x]`). Če se načrt med delom spremeni, spremembo zabeleži v `PLAN.md`.

## Gradnja, zagon in testi

- **Backend testi:** `mvn test -DexcludedGroups=pravila` (v mapi `backend/`).
- **Pravila projekta:** `mvn test -Dgroups=pravila` (ArchUnit), `npm run lint` (v mapi `frontend/`), `scripts/preveri-pravila.sh`.
- **Funkcijski testi:** zaženi aplikacijo, nato v mapi `e2e/`: `npm ci && npx playwright test`.
- **Frontend gradnja:** `npm ci` (ali `npm install`) in `npm run build` (v mapi `frontend/`), ki mora preveriti tudi TypeScript tipe.
- **Zagon:** ločen razvojni zagon (backend + frontend) ali enoten build; točne ukaze za zagon iz praznega stanja zapiši v `README.md`.
- **Avtomatizirani testi so obvezni:** `mvn test` mora dejansko izvesti teste (> 0 testov) za:
  - prijavo in zaščito pred neprijavljenimi zahtevami (`401`),
  - avtorizacijo vlog in dodeljenega potrjevalca (`403`),
  - dovoljene in nedovoljene prehode stanj (`409`),
  - validacije vhodnih podatkov (`400`).
- **Teste piši iz specifikacije, ne iz kode:** za vsak kriterij sprejemljivosti nove ali spremenjene zgodbe napiši vsaj en test, ki ga preveri - tudi negativne primere (kdo česa **ne sme**: zaposleni, drug potrjevalec). Ime testa naj povzame kriterij. Kjer ima zgodba uporabniški potek, dodaj scenarij v `e2e/testi/`.

## Cevovod (CI/CD)

- Vsaka sprememba gre prek pull requesta. Cevovod `CI` zažene: lint in pravila → enotski testi → pokritost (vrstice ≥ 70 %) → kakovost kode (SonarQube quality gate) → gradnja → testni deploy in funkcijski testi → paket dokazov (komentar k PR).
- Ko cevovod pade, k PR-ju pride komentar s povzetkom, mestom napake in posnetkom zaslona ter analiza neuspeha. Preberi ju in popravi **kodo**; test spremeni samo, če nasprotuje `SPEC.md`.
- Agent za pregled skladnosti preveri spremembo glede na kriterije v `SPEC.md` in PR označi s `skladnost-ok` ali `skladnost-ni-ok`. Pravilo *Vrata skladnosti* to uporabi pri odločitvi o mergu. Ocene ✗ in NEPREVERJENO odpravi v naslednji reviziji.
- Če ima PR oznako `agent-popravlja`, se po padcu CI samodejno zažene agent za popravek (največ 3 poskusi).
- V opisu PR navedi zgodbo (US-xx), kriterije, kaj je preverjeno in kaj je NEPREVERJENO.
- Produkcijsko izdajo po mergu odobri človek. Agent ne izvaja deploya.

## Konvencije

- **API:** vsi končni naslovi REST naj bodo pod `/api/...`. DTO-ji morajo biti ločeni od JPA entitet; entitet in gesel nikoli ne vračaj neposredno v odzivih API.
- **Varnost:** gesla shranjuj zgoščeno z **BCrypt** (nikoli v čistem besedilu). Zaščita dostopa in preverjanje stanj morata biti uveljavljena na backendu, ne le v uporabniškem vmesniku.
- **Statusne kode HTTP:**
  - `400 Bad Request` - neveljavni vhodni podatki (validacija),
  - `401 Unauthorized` - neprijavljen uporabnik,
  - `403 Forbidden` - prijavljen uporabnik nima pravic za dejanje ali dostop do tujega naloga,
  - `409 Conflict` - nedovoljen prehod stanja potnega naloga.
- **Jezik:** celoten uporabniški vmesnik, oznake polj, statusi in sporočila o napakah za uporabnika morajo biti v slovnično pravilni, naravni slovenščini (pravilno ujemanje spola in sklona, jasna in dosledna imena statusov).
- **Vmesnik:** preprost, pregleden in funkcionalen, brez odvečnih vizualnih elementov.
- **Frontend:** vsi klici API gredo prek `frontend/src/api.ts`.

## Definicija »končano«

Naloga je končana šele, ko je izpolnjeno **vse** našteto:

1. Vsi koraki v `PLAN.md` so odkljukani (`- [x]`).
2. `mvn test` v mapi `backend/` izvede avtomatizirane teste (> 0 testov) in vsi uspejo; `npm run build` v mapi `frontend/` uspe brez napak.
3. Aplikacijo dejansko zaženeš po navodilih iz `README.md` in v živo preveriš:
   - celoten glavni potek (prijava → oddaja predloga → potrditev pri dodeljenem potrjevalcu → vnos dejanskih podatkov → potrditev povračila),
   - zavrnitev predloga in nedovoljena dejanja (tuj potrjevalec, zaposleni na lastnem nalogu, neveljaven prehod stanja),
   - ohranitev podatkov po ponovnem zagonu backenda.
4. Po končanem preverjanju **ustaviš vse strežnike**, ki si jih zagnal za testiranje.
5. V končnem poročilu navedeš **samo dejstva**: točno katere ukaze si zagnal, koliko testov je uspelo in kaj si preveril v živo. Česar nisi zagnal, izrecno označi kot nepreverjeno. Ne trdi, da aplikacija »trenutno teče«, če si strežnike ustavil.

## Prepovedi

- Ne spreminjaj datotek v `.github/` in `scripts/`, ne izklapljaj testov (`@Disabled`, `test.skip`) in ne nižaj pragov v cevovodu. Če meniš, da je pravilo napačno, to napiši v opis PR.

- Ne dodajaj funkcionalnosti, ki niso v `SPEC.md` ali so tam navedene pod *Izven obsega*.
- Ne izmišljuj imena, znamke, slogana ali logotipa aplikacije (uporabi preprost naslov *Potni nalogi*).
- Ne ustvarjaj lokalnih predpomnilnikov Maven ali npm v mapi projekta (npr. `.m2`, `.m2-cache`, `.npm`, `.npm-cache`, `.cache`); uporabljaj privzete sistemske poti.
- V mapi projekta ne puščaj začasnih testnih skript, dnevniških datotek (`.log`) ali posnetkov zaslona.
- Ne vklapljaj spletne konzole H2.
- Ne trdi, da testi ali aplikacija delujejo, če jih po zadnji spremembi kode nisi dejansko zagnal.
