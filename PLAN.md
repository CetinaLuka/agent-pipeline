# PLAN — Potni nalogi

1. - [x] Podatkovni model in varnost: entiteti `Uporabnik` (vloga, dodeljeni potrjevalec, BCrypt geslo) in `PotniNalog` (stanja, predvideni/dejanski podatki), H2 v datoteki, seed testnih uporabnikov, Spring Security s sejo (401 za neprijavljene, H2 konzola izklopljena).
2. - [x] Backend API pod `/api`: prijava/odjava/trenutni uporabnik, seznam in podrobnosti nalogov, oddaja predloga, potrditev/zavrnitev, vnos dejanskih podatkov, potrditev povračila; DTO-ji, validacija (400), avtorizacija (403), prehodi stanj (409), slovenska sporočila o napakah.
3. - [x] Avtomatizirani testi (`mvn test`): 401, 403 (vloge in tuj potrjevalec/zaposleni), 409 (nedovoljeni prehodi), 400 (validacije), celoten uspešen potek.
4. - [x] Frontend (React 19 + TypeScript + Vite): prijava, glava z imenom/vlogo/odjavo, seznam nalogov, obrazec za predlog, podrobnosti z akcijami glede na vlogo in stanje, obrazec za dejanske podatke; vse v slovenščini; `npm run build`.
5. - [x] `README.md` z ukazi za gradnjo in zagon iz čistega stanja ter testnimi uporabniki.
6. - [x] Končno preverjanje v živo (vrata 8000 backend, 8001 frontend): glavni potek, zavrnitev, nedovoljena dejanja (tuj potrjevalec, zaposleni na lastnem nalogu, neveljaven prehod), ohranitev podatkov po ponovnem zagonu backenda; ustavitev strežnikov in čiščenje začasnih datotek.

## Spremembe načrta

- Prijava: namesto razveljavitve seje ob prijavi se uporabi `changeSessionId()` (zaščita pred fiksacijo seje, deluje tudi v MockMvc testih).
- Datoteka `tsconfig.tsbuildinfo` se piše v `frontend/node_modules/.tmp/`, da v projektu ne ostajajo začasne datoteke.
