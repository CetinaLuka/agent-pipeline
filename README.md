# Potni nalogi

Interna spletna aplikacija za upravljanje potnih nalogov (oddaja predloga, potrditev/zavrnitev, vnos dejanskih podatkov in poročila, potrditev povračila).

- `backend/` - Java 25, Spring Boot 3.5 (Web, Data JPA, Security, Validation), H2 v datoteki `backend/data/potni-nalogi.mv.db`.
- `frontend/` - React 19, TypeScript, Vite.

## Predpogoji

- Java 25 (JDK) in Maven 3.9+
- Node.js 20.19+ (ali 22.12+) in npm

## Testi in gradnja

```bash
cd backend
mvn test            # avtomatizirani testi API-ja (401, 403, 409, 400, glavni potek)

cd ../frontend
npm ci
npm run build       # preverjanje TypeScript tipov + produkcijska gradnja
```

## Zagon (razvojni način, iz čistega stanja)

V dveh terminalih:

```bash
# 1. terminal - backend na http://localhost:8000
cd backend
mvn spring-boot:run
```

```bash
# 2. terminal - frontend na http://localhost:8001
cd frontend
npm ci
npm run dev
```

Aplikacijo odprite na **http://localhost:8001**. Vite zahtevke na `/api/...` posreduje backendu na vratih 8000.

Namesto `npm run dev` lahko uporabite tudi produkcijsko gradnjo: `npm run build && npm run preview` (prav tako na vratih 8001 s posredovanjem na backend).

Podatkovna baza se ustvari ob prvem zagonu v `backend/data/` in se ohrani med ponovnimi zagoni. Za začetek s prazno bazo ustavite backend in izbrišite mapo `backend/data/`. Spletna konzola H2 je izklopljena.

## Cevovod CI/CD

- `.github/workflows/ci.yml` - za vsak PR: lint in pravila (ESLint, ArchUnit, `scripts/preveri-pravila.sh`), enotski testi, kakovost (pokritost ≥ 70 %), gradnja enega `.jar` z vgrajenim frontendom, testni deploy in funkcijski testi v brskalniku (`e2e/`). Ob padcu funkcijskih testov k PR doda komentar s posnetki zaslona; ko uspejo, PR deploya na testni stack v Portainerju.
- `.github/workflows/izdaja.yml` - po mergu v `main`: isti cevovod, paket dokazov in produkcija, ki čaka na odobritev v okolju `production` in nato deploya stack na Portainer (`compose.yaml`).
- `.github/workflows/agentni-pregled.md` - agentni pregled (GitHub Agentic Workflows, Copilot); pred uporabo ga prevedi z `gh aw compile`.
- `.github/workflows/pravila-ekipe.yml` - zaščita (avtor, cevovod, testi) in vrata skladnosti; `agentna-zanka.yml` - zanka popravkov in sprožitev pregleda.
- `.github/workflows/samodejni-popravek.yml` - po padcu CI sproži agenta (`@codex` ali `@copilot`) za popravek, največ 3 krat.

## Funkcijski testi lokalno

```bash
# aplikacija mora teči na http://localhost:8000 (en .jar ali backend + frontend build)
cd e2e
npm ci
npx playwright install chromium
npx playwright test          # BASE_URL=http://... za drug naslov
```

## Testni uporabniki

Ustvarijo se samodejno ob prvem zagonu (če še ne obstajajo). Geslo je za vse enako: `Geslo123!`

| Ime in priimek | E-pošta | Vloga | Dodeljeni potrjevalec |
|---|---|---|---|
| Ana Novak | `ana.novak@podjetje.si` | Zaposleni | Marko Kovač |
| Luka Horvat | `luka.horvat@podjetje.si` | Zaposleni | Nina Vidmar |
| Marko Kovač | `marko.kovac@podjetje.si` | Potrjevalec | – |
| Nina Vidmar | `nina.vidmar@podjetje.si` | Potrjevalec | – |

## API (pregled)

Vsi končni naslovi so pod `/api`. Prijava je sejna (piškotek).

| Metoda | Pot | Opis |
|---|---|---|
| POST | `/api/auth/login` | prijava (`{ "email", "geslo" }`) |
| POST | `/api/auth/logout` | odjava |
| GET | `/api/auth/me` | trenutni uporabnik |
| GET | `/api/nalogi` | seznam vidnih nalogov |
| GET | `/api/nalogi/{id}` | podrobnosti naloga |
| POST | `/api/nalogi` | oddaja predloga (zaposleni) |
| POST | `/api/nalogi/{id}/potrditev` | potrditev predloga (dodeljeni potrjevalec) |
| POST | `/api/nalogi/{id}/zavrnitev` | zavrnitev predloga (dodeljeni potrjevalec) |
| POST | `/api/nalogi/{id}/porocilo` | vnos dejanskih podatkov in poročila (avtor) |
| POST | `/api/nalogi/{id}/povracilo` | potrditev povračila (dodeljeni potrjevalec) |

Statusne kode: `400` neveljavni podatki, `401` neprijavljen uporabnik, `403` ni pravic, `404` nalog ne obstaja, `409` nedovoljen prehod stanja.
