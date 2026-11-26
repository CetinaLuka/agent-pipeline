# SPEC.md - Potni nalogi

## Namen

Interna spletna aplikacija za upravljanje potnih nalogov v slovenskem podjetju. Omogoča oddajo predloga potnega naloga, potrditev ali zavrnitev predloga, vnos dejanskih podatkov in poročila po opravljeni poti ter potrditev povračila stroškov.

Naslov aplikacije v vmesniku naj bo preprosto **Potni nalogi**.

## Uporabniki, vloge in testni računi

Sistem pozna dve ločeni vlogi: **Zaposleni** in **Potrjevalec**. Vsak uporabnik ima ime, priimek, e-pošto (uporabniško ime) in zgoščeno geslo. Vsak zaposleni ima dodeljenega natanko enega potrjevalca (nadrejenega).

Ob prvem zagonu na prazni bazi naj aplikacija ustvari naslednje testne uporabnike (če še ne obstajajo):

| Ime in priimek | E-pošta | Geslo | Vloga | Dodeljeni potrjevalec |
|---|---|---|---|---|
| Ana Novak | `ana.novak@podjetje.si` | `Geslo123!` | Zaposleni | Marko Kovač |
| Luka Horvat | `luka.horvat@podjetje.si` | `Geslo123!` | Zaposleni | Nina Vidmar |
| Marko Kovač | `marko.kovac@podjetje.si` | `Geslo123!` | Potrjevalec | – |
| Nina Vidmar | `nina.vidmar@podjetje.si` | `Geslo123!` | Potrjevalec | – |

### Pravila dostopa in vidnosti

- Neprijavljen uporabnik vidi samo prijavni obrazec. Vsi zaščiteni API klici vrnejo `401 Unauthorized`.
- **Zaposleni** vidi samo svoje potne naloge. Ne more videti tujih nalogov (`403`) in ne more izvajati dejanj potrjevalca (`403`).
- **Potrjevalec** vidi samo potne naloge sebi dodeljenih zaposlenih (Marko vidi le Anine, Nina le Lukove). Ne more oddajati predlogov ali poročil (`403`) ter ne more pregledovati, potrjevati ali zavračati nalogov drugih zaposlenih (`403`).
- Vsa pravila dostopa morajo veljati na backend API-ju in v uporabniškem vmesniku.

## Stanja potnega naloga in dovoljeni prehodi

| Koda stanja | Oznaka v vmesniku | Opis |
|---|---|---|
| `ODDANO` | Oddano | Predlog je oddan in čaka na odločitev potrjevalca |
| `ODOBRENO` | Odobreno | Predlog je potrjen; zaposleni lahko po poti vnese dejanske podatke |
| `ZAVRNJENO` | Zavrnjeno | Predlog je zavrnjen (končno stanje) |
| `CAKA_NA_POVRACILO` | Čaka na povračilo | Dejanski podatki in poročilo so oddani; čaka na potrditev povračila |
| `VRNJENO_V_POPRAVEK` | Vrnjeno v popravek | Potrjevalec je povračilo zavrnil z razlogom; zaposleni popravi dejanske podatke in poročilo |
| `POVRNJENO` | Povrnjeno | Povračilo stroškov je potrjeno (končno stanje) |

### Dovoljeni prehodi

| Začetno stanje | Dejanje | Kdo sme | Končno stanje |
|---|---|---|---|
| *(nov nalog)* | Oddaja predloga | Zaposleni | `ODDANO` |
| `ODDANO` | Potrditev predloga | Dodeljeni potrjevalec | `ODOBRENO` |
| `ODDANO` | Zavrnitev predloga | Dodeljeni potrjevalec | `ZAVRNJENO` |
| `ODOBRENO` | Vnos dejanskih podatkov in poročila | Zaposleni (avtor naloga) | `CAKA_NA_POVRACILO` |
| `CAKA_NA_POVRACILO` | Potrditev povračila | Dodeljeni potrjevalec | `POVRNJENO` |
| `CAKA_NA_POVRACILO` | Zavrnitev povračila z razlogom | Dodeljeni potrjevalec | `VRNJENO_V_POPRAVEK` |
| `VRNJENO_V_POPRAVEK` | Popravek dejanskih podatkov in poročila | Zaposleni (avtor naloga) | `CAKA_NA_POVRACILO` |

Vsak drug prehod (npr. potrditev povračila brez poročila ali na neodobrenem nalogu, vnos poročila na nalogu v stanju `ODDANO` ali `ZAVRNJENO`, ponovna potrditev ali zavrnitev že obdelanega naloga) mora backend zavrniti s `409 Conflict`.

## Uporabniške zgodbe in kriteriji sprejemljivosti

### US-01: Prijava, odjava in obstojnost podatkov

Kot uporabnik se želim prijaviti z e-pošto in geslom, da dostopam do svojih nalogov glede na svojo vlogo.

- [ ] Prijava z veljavno e-pošto in geslom uspe; napačni podatki prikažejo jasno slovensko sporočilo o napaki.
- [ ] V glavi vmesnika so prikazani ime, priimek in vloga prijavljenega uporabnika ter gumb za odjavo.
- [ ] Po odjavi uporabnik ne more več dostopati do zaščitenih podatkov.
- [ ] Vsi oddani nalogi in spremembe stanj se ohranijo po ponovnem zagonu backenda (H2 v datoteki).

### US-02: Oddaja predloga potnega naloga

Kot zaposleni želim oddati predlog potnega naloga, da ga moj potrjevalec pregleda pred potjo.

- [ ] Obrazec je na voljo samo prijavljenemu zaposlenemu in vsebuje polja: **lokacija**, **predvideni čas odhoda**, **predvideni čas vrnitve** in **stroškovno mesto**.
- [ ] Vsa polja so obvezna; besedilna polja ne smejo biti prazna ali vsebovati samo presledkov.
- [ ] Predvideni čas vrnitve ne sme biti pred predvidenim časom odhoda (vrnitev >= odhod).
- [ ] Neveljaven vnos backend zavrne s `400 Bad Request`, vmesnik pa prikaže razumljivo slovensko sporočilo o napaki.
- [ ] Po uspešni oddaji ima nalog status `ODDANO`, prikaže se na seznamu zaposlenega in pri njegovem dodeljenem potrjevalcu.

### US-03: Potrditev ali zavrnitev predloga

Kot potrjevalec želim potrditi ali zavrniti predlog svojega zaposlenega, da je znano, ali je pot odobrena.

- [ ] Pri nalogu s statusom `ODDANO` vidi dodeljeni potrjevalec akciji **Potrdi** in **Zavrni** (razlog zavrnitve ni zahtevan).
- [ ] Potrditev spremeni status v `ODOBRENO`, zavrnitev pa v `ZAVRNJENO`.
- [ ] Zaposleni takoj vidi posodobljen status svojega naloga.
- [ ] Drug potrjevalec ali zaposleni dejanja ne more izvesti (`403 Forbidden`).
- [ ] Poskus potrditve ali zavrnitve naloga v kateremkoli drugem stanju vrne `409 Conflict`.

### US-04: Vnos dejanskih podatkov in poročila po poti

Kot zaposleni želim po opravljeni poti vnesti dejanske čase, stroške in poročilo, da lahko potrjevalec potrdi povračilo.

- [ ] Obrazec za vnos je na voljo samo avtorju naloga in samo za nalog s statusom `ODOBRENO` (ali `VRNJENO_V_POPRAVEK`, glej US-06).
- [ ] Vsebuje polja: **dejanski čas odhoda**, **dejanski čas vrnitve**, **znesek stroškov (EUR)** in **besedilno poročilo**.
- [ ] Vsa polja so obvezna; besedilno poročilo ne sme biti prazno.
- [ ] Dejanski čas vrnitve ne sme biti pred dejanskim časom odhoda (vrnitev >= odhod).
- [ ] Znesek stroškov je v EUR, strogo večji od `0` (`> 0`) in ima največ 2 decimalki.
- [ ] Neveljaven vnos vrne `400 Bad Request`; poskus vnosa pri drugem statusu vrne `409 Conflict`; tuj uporabnik ali potrjevalec prejme `403 Forbidden`.
- [ ] Po uspešnem vnosu se status naloga spremeni v `CAKA_NA_POVRACILO`.

### US-05: Potrditev povračila stroškov

Kot potrjevalec želim pregledati poročilo in dejanske stroške ter potrditi povračilo, da se potni nalog zaključi.

- [ ] Akcija **Potrdi povračilo** je na voljo samo dodeljenemu potrjevalcu in samo za nalog s statusom `CAKA_NA_POVRACILO`.
- [ ] Potrjevalec vidi predvidene in dejanske čase, lokacijo, stroškovno mesto, znesek stroškov v EUR ter besedilno poročilo.
- [ ] Po potrditvi se status spremeni v `POVRNJENO`.
- [ ] Drug potrjevalec ali zaposleni prejme `403 Forbidden`.
- [ ] Poskus potrditve povračila v kateremkoli drugem stanju (`ODDANO`, `ODOBRENO`, `ZAVRNJENO`, `POVRNJENO`) vrne `409 Conflict`.

### US-06: Zavrnitev povračila z razlogom *(SPEC v2)*

Kot potrjevalec želim zavrniti povračilo z razlogom, da zaposleni popravi dejanske podatke ali poročilo in jih ponovno odda.

- [ ] Akcija **Zavrni povračilo** je na voljo samo dodeljenemu potrjevalcu in samo za nalog s statusom `CAKA_NA_POVRACILO`.
- [ ] Razlog vračila je obvezen; prazen razlog ali razlog iz samih presledkov backend zavrne s `400 Bad Request`.
- [ ] Po zavrnitvi je status `VRNJENO_V_POPRAVEK`; zaposleni in potrjevalec vidita razlog vračila.
- [ ] Zaposleni (avtor naloga) lahko pri nalogu s statusom `VRNJENO_V_POPRAVEK` ponovno vnese dejanske podatke in poročilo; po oddaji je status `CAKA_NA_POVRACILO`.
- [ ] Drug potrjevalec ali zaposleni zavrnitve povračila ne more izvesti (`403 Forbidden`).
- [ ] Zavrnitev povračila v kateremkoli drugem stanju vrne `409 Conflict`.

## Izven obsega

Naslednjih funkcionalnosti in elementov **ne** implementiraj:

- nadzorne plošče s KPI karticami, števci nalogov, povzetki ali grafi;
- izmišljeno ime, znamka, slogan ali logotip aplikacije;
- urejanje ali brisanje že oddanih predlogov in poročil;
- registracija novih uporabnikov, upravljanje oseb ali vlog v vmesniku, ponastavitev gesla;
- priloge (računi, dokumenti), več valut, samodejni izračun dnevnic ali kilometrine;
- e-poštna obvestila, izvoz (PDF/CSV), iskanje ali napredno filtriranje.
