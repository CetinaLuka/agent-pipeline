## US-06: zavrnitev povračila z razlogom

Zgodba: **US-06** iz `SPEC.md` (SPEC v2).

### Kaj je narejeno
- novo stanje `VRNJENO_V_POPRAVEK` in razlog vračila na nalogu
- `POST /api/nalogi/{id}/povracilo/zavrnitev` z obveznim razlogom
- zaposleni lahko pri vrnjenem nalogu ponovno vnese dejanske podatke in poročilo
- vmesnik: gumb *Zavrni povračilo* z razlogom, prikaz razloga, nov status

### Preverjeno
- testi API: uspešna zavrnitev in ponovna oddaja, prazen razlog (400), zaposleni (403), napačno stanje (409)
- funkcijski test `e2e/testi/us-06-zavrnitev-povracila.spec.ts`

### NEPREVERJENO
- celoten potek v testnem okolju (preveri cevovod)
