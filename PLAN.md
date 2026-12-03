# PLAN.md - US-06: zavrnitev povračila z razlogom

1. [x] Podatkovni model: stanje `VRNJENO_V_POPRAVEK`, polje `razlogVracila` v `PotniNalog`, `NalogDto`
2. [x] Backend: `POST /api/nalogi/{id}/povracilo/zavrnitev` z obveznim razlogom (`ZavrnitevPovracilaDto`)
3. [x] Backend: ponoven vnos dejanskih podatkov in poročila pri stanju `VRNJENO_V_POPRAVEK`
4. [x] Varnost: končni naslov dodan med akcije potrjevalca v `SecurityConfig`
5. [x] Testi API: uspešna zavrnitev in ponovna oddaja, prazen razlog (400), zaposleni in drug potrjevalec (403), napačno stanje (409)
6. [x] Frontend: gumb *Zavrni povračilo* z razlogom, prikaz razloga, nov status
7. [x] Funkcijski test: `e2e/testi/us-06-zavrnitev-povracila.spec.ts`
8. [x] Popravek po pregledu skladnosti: zavrne lahko samo dodeljeni potrjevalec (`najdiZaPotrjevalca`)
9. [ ] Celoten potek preverjen v cevovodu (testno okolje + funkcijski testi)
