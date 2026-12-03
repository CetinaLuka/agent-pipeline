package si.podjetje.potninalogi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import si.podjetje.potninalogi.model.Uporabnik;
import si.podjetje.potninalogi.repo.PotniNalogRepository;
import si.podjetje.potninalogi.repo.UporabnikRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PotniNalogiApiTest {

    static final String ANA = "ana.novak@podjetje.si";
    static final String LUKA = "luka.horvat@podjetje.si";
    static final String MARKO = "marko.kovac@podjetje.si";
    static final String NINA = "nina.vidmar@podjetje.si";
    static final String GESLO = "Geslo123!";

    static final String VELJAVEN_PREDLOG = """
            {"lokacija":"Ljubljana","predvidenOdhod":"2026-12-01T08:00","predvidenaVrnitev":"2026-12-01T17:00",
             "stroskovnoMesto":"SM-100"}""";
    static final String VELJAVNO_POROCILO = """
            {"dejanskiOdhod":"2026-12-01T08:15","dejanskaVrnitev":"2026-12-01T18:00","znesekStroskov":42.50,
             "porocilo":"Sestanek s stranko je bil uspešen."}""";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired PotniNalogRepository nalogi;
    @Autowired UporabnikRepository uporabniki;

    @BeforeEach
    void pocisti() {
        nalogi.deleteAll();
    }

    // ---------- pomožne metode ----------

    MockHttpSession prijava(String email) throws Exception {
        MockHttpSession seja = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(seja).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"geslo\":\"" + GESLO + "\"}"))
                .andExpect(status().isOk());
        return seja;
    }

    ResultActions postJson(MockHttpSession seja, String url, String telo) throws Exception {
        return mvc.perform(post(url).session(seja).contentType(MediaType.APPLICATION_JSON).content(telo));
    }

    ResultActions akcija(MockHttpSession seja, long id, String akcija) throws Exception {
        return mvc.perform(post("/api/nalogi/" + id + "/" + akcija).session(seja));
    }

    long oddajPredlog(MockHttpSession seja) throws Exception {
        MvcResult r = postJson(seja, "/api/nalogi", VELJAVEN_PREDLOG)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ODDANO"))
                .andReturn();
        JsonNode n = mapper.readTree(r.getResponse().getContentAsString());
        return n.get("id").asLong();
    }

    // ---------- prijava in 401 ----------

    @Test
    void geslaSoShranjenaZBcrypt() {
        Uporabnik ana = uporabniki.findByEmailIgnoreCase(ANA).orElseThrow();
        assertThat(ana.getGesloHash()).startsWith("$2").isNotEqualTo(GESLO);
        assertThat(ana.getPotrjevalec().getEmail()).isEqualTo(MARKO);
    }

    @Test
    void uspesnaPrijavaVrnePodatkeUporabnikaBrezGesla() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ANA + "\",\"geslo\":\"" + GESLO + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ime").value("Ana"))
                .andExpect(jsonPath("$.priimek").value("Novak"))
                .andExpect(jsonPath("$.vloga").value("ZAPOSLENI"))
                .andExpect(jsonPath("$.gesloHash").doesNotExist())
                .andExpect(jsonPath("$.geslo").doesNotExist());
    }

    @Test
    void napacnoGesloVrne401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ANA + "\",\"geslo\":\"napacno\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.sporocilo").value("Napačna e-pošta ali geslo."));
    }

    @Test
    void neprijavljenUporabnikPrejme401() throws Exception {
        mvc.perform(get("/api/nalogi")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/nalogi/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/nalogi").contentType(MediaType.APPLICATION_JSON).content(VELJAVEN_PREDLOG))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/nalogi/1/potrditev")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/nalogi/1/zavrnitev")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/nalogi/1/porocilo").contentType(MediaType.APPLICATION_JSON)
                .content(VELJAVNO_POROCILO)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/nalogi/1/povracilo")).andExpect(status().isUnauthorized());
    }

    @Test
    void poOdjaviDostopNiVecMogoc() throws Exception {
        MockHttpSession ana = prijava(ANA);
        mvc.perform(get("/api/nalogi").session(ana)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").session(ana)).andExpect(status().isNoContent());
        mvc.perform(get("/api/nalogi").session(ana)).andExpect(status().isUnauthorized());
    }

    // ---------- glavni potek ----------

    @Test
    void celotenGlavniPotek() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = oddajPredlog(ana);

        mvc.perform(get("/api/nalogi").session(marko))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].avtor").value("Ana Novak"));

        akcija(marko, id, "potrditev").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ODOBRENO"));
        mvc.perform(get("/api/nalogi/" + id).session(ana)).andExpect(jsonPath("$.status").value("ODOBRENO"));

        postJson(ana, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CAKA_NA_POVRACILO"));

        mvc.perform(get("/api/nalogi/" + id).session(marko))
                .andExpect(jsonPath("$.znesekStroskov").value(42.5))
                .andExpect(jsonPath("$.porocilo").value("Sestanek s stranko je bil uspešen."))
                .andExpect(jsonPath("$.lokacija").value("Ljubljana"))
                .andExpect(jsonPath("$.stroskovnoMesto").value("SM-100"));

        akcija(marko, id, "povracilo").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("POVRNJENO"));
    }

    @Test
    void zavrnitevPredloga() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = oddajPredlog(ana);
        akcija(marko, id, "zavrnitev").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ZAVRNJENO"));
        mvc.perform(get("/api/nalogi/" + id).session(ana)).andExpect(jsonPath("$.status").value("ZAVRNJENO"));
    }

    // ---------- 403 ----------

    @Test
    void vidnostNalogovJeOmejena() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession luka = prijava(LUKA);
        MockHttpSession nina = prijava(NINA);
        long id = oddajPredlog(ana);

        mvc.perform(get("/api/nalogi").session(luka)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/nalogi").session(nina)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/nalogi/" + id).session(luka)).andExpect(status().isForbidden());
        mvc.perform(get("/api/nalogi/" + id).session(nina)).andExpect(status().isForbidden());
    }

    @Test
    void tujPotrjevalecNeMoreIzvajatiDejanj() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession nina = prijava(NINA);
        long id = oddajPredlog(ana);
        akcija(nina, id, "potrditev").andExpect(status().isForbidden());
        akcija(nina, id, "zavrnitev").andExpect(status().isForbidden());
        akcija(nina, id, "povracilo").andExpect(status().isForbidden());
    }

    @Test
    void zaposleniNeMoreIzvajatiDejanjPotrjevalca() throws Exception {
        MockHttpSession ana = prijava(ANA);
        long id = oddajPredlog(ana);
        akcija(ana, id, "potrditev").andExpect(status().isForbidden());
        akcija(ana, id, "zavrnitev").andExpect(status().isForbidden());
        akcija(ana, id, "povracilo").andExpect(status().isForbidden());
    }

    @Test
    void potrjevalecNeMoreOddatiPredlogaAliPorocila() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = oddajPredlog(ana);
        akcija(marko, id, "potrditev").andExpect(status().isOk());
        postJson(marko, "/api/nalogi", VELJAVEN_PREDLOG).andExpect(status().isForbidden());
        postJson(marko, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO).andExpect(status().isForbidden());
    }

    @Test
    void tujZaposleniNeMoreVnestiPorocila() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession luka = prijava(LUKA);
        MockHttpSession marko = prijava(MARKO);
        long id = oddajPredlog(ana);
        akcija(marko, id, "potrditev").andExpect(status().isOk());
        postJson(luka, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO).andExpect(status().isForbidden());
    }

    // ---------- 409 ----------

    @Test
    void nedovoljeniPrehodiVrnejo409() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = oddajPredlog(ana);

        // ODDANO: poročilo in povračilo nista dovoljena
        postJson(ana, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO).andExpect(status().isConflict());
        akcija(marko, id, "povracilo").andExpect(status().isConflict());

        // ODOBRENO: ponovna potrditev/zavrnitev in povračilo niso dovoljeni
        akcija(marko, id, "potrditev").andExpect(status().isOk());
        akcija(marko, id, "potrditev").andExpect(status().isConflict());
        akcija(marko, id, "zavrnitev").andExpect(status().isConflict());
        akcija(marko, id, "povracilo").andExpect(status().isConflict());

        // CAKA_NA_POVRACILO: ponovni vnos poročila ni dovoljen
        postJson(ana, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO).andExpect(status().isOk());
        postJson(ana, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO).andExpect(status().isConflict());
        akcija(marko, id, "potrditev").andExpect(status().isConflict());

        // POVRNJENO: končno stanje
        akcija(marko, id, "povracilo").andExpect(status().isOk());
        akcija(marko, id, "povracilo").andExpect(status().isConflict());
        akcija(marko, id, "zavrnitev").andExpect(status().isConflict());
        postJson(ana, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO).andExpect(status().isConflict());
    }

    @Test
    void zavrnjenNalogJeKoncnoStanje() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = oddajPredlog(ana);
        akcija(marko, id, "zavrnitev").andExpect(status().isOk());
        akcija(marko, id, "potrditev").andExpect(status().isConflict());
        akcija(marko, id, "zavrnitev").andExpect(status().isConflict());
        akcija(marko, id, "povracilo").andExpect(status().isConflict());
        postJson(ana, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO).andExpect(status().isConflict());
    }

    // ---------- 400 ----------

    @Test
    void neveljavenPredlogVrne400() throws Exception {
        MockHttpSession ana = prijava(ANA);
        postJson(ana, "/api/nalogi", """
                {"lokacija":"   ","predvidenOdhod":"2026-12-01T08:00","predvidenaVrnitev":"2026-12-01T17:00",
                 "stroskovnoMesto":"SM-100"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.lokacija").value("Lokacija je obvezna."));
        postJson(ana, "/api/nalogi", """
                {"lokacija":"Koper","predvidenOdhod":"2026-12-01T08:00","predvidenaVrnitev":"2026-12-01T17:00",
                 "stroskovnoMesto":" "}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.stroskovnoMesto").exists());
        postJson(ana, "/api/nalogi", """
                {"lokacija":"Koper","predvidenOdhod":"2026-12-02T08:00","predvidenaVrnitev":"2026-12-01T17:00",
                 "stroskovnoMesto":"SM-1"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.predvidenaVrnitev")
                        .value("Predvideni čas vrnitve ne sme biti pred predvidenim časom odhoda."));
        postJson(ana, "/api/nalogi", "{\"lokacija\":\"Koper\",\"stroskovnoMesto\":\"SM-1\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.predvidenOdhod").exists())
                .andExpect(jsonPath("$.napake.predvidenaVrnitev").exists());
        postJson(ana, "/api/nalogi", "{\"lokacija\":\"Koper\",\"predvidenOdhod\":\"ni-datum\"}")
                .andExpect(status().isBadRequest());
        assertThat(nalogi.count()).isZero();
    }

    @Test
    void enakCasOdhodaInVrnitveJeDovoljen() throws Exception {
        MockHttpSession ana = prijava(ANA);
        postJson(ana, "/api/nalogi", """
                {"lokacija":"Celje","predvidenOdhod":"2026-12-01T08:00","predvidenaVrnitev":"2026-12-01T08:00",
                 "stroskovnoMesto":"SM-2"}""")
                .andExpect(status().isCreated());
    }

    @Test
    void neveljavnoPorociloVrne400() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = oddajPredlog(ana);
        akcija(marko, id, "potrditev").andExpect(status().isOk());
        String url = "/api/nalogi/" + id + "/porocilo";

        postJson(ana, url, porocilo("2026-12-01T08:00", "2026-12-01T18:00", "0", "Poročilo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.znesekStroskov").value("Znesek stroškov mora biti večji od 0 EUR."));
        postJson(ana, url, porocilo("2026-12-01T08:00", "2026-12-01T18:00", "-5", "Poročilo"))
                .andExpect(status().isBadRequest());
        postJson(ana, url, porocilo("2026-12-01T08:00", "2026-12-01T18:00", "10.555", "Poročilo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.znesekStroskov").value("Znesek stroškov ima lahko največ 2 decimalki."));
        postJson(ana, url, porocilo("2026-12-01T08:00", "2026-12-01T18:00", "10.50", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.porocilo").value("Poročilo je obvezno."));
        postJson(ana, url, porocilo("2026-12-02T08:00", "2026-12-01T18:00", "10.50", "Poročilo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.dejanskaVrnitev").exists());
        postJson(ana, url, "{\"porocilo\":\"Poročilo\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.dejanskiOdhod").exists())
                .andExpect(jsonPath("$.napake.znesekStroskov").exists());

        mvc.perform(get("/api/nalogi/" + id).session(ana)).andExpect(jsonPath("$.status").value("ODOBRENO"));
        postJson(ana, url, porocilo("2026-12-01T08:00", "2026-12-01T18:00", "0.01", "Poročilo"))
                .andExpect(status().isOk());
    }

    // ---------- US-06: zavrnitev povračila z razlogom ----------

    static final String RAZLOG = "{\"razlog\":\"Manjka račun za parkirnino.\"}";

    long nalogKiCakaNaPovracilo(MockHttpSession ana, MockHttpSession marko) throws Exception {
        long id = oddajPredlog(ana);
        akcija(marko, id, "potrditev").andExpect(status().isOk());
        postJson(ana, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CAKA_NA_POVRACILO"));
        return id;
    }

    @Test
    void zavrnitevPovracilaVrneNalogVPopravek() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = nalogKiCakaNaPovracilo(ana, marko);

        postJson(marko, "/api/nalogi/" + id + "/povracilo/zavrnitev", RAZLOG)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VRNJENO_V_POPRAVEK"))
                .andExpect(jsonPath("$.razlogVracila").value("Manjka račun za parkirnino."));
        mvc.perform(get("/api/nalogi/" + id).session(ana))
                .andExpect(jsonPath("$.razlogVracila").value("Manjka račun za parkirnino."));

        postJson(ana, "/api/nalogi/" + id + "/porocilo", VELJAVNO_POROCILO)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CAKA_NA_POVRACILO"));
    }

    @Test
    void zavrnitevPovracilaBrezRazlogaVrne400() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = nalogKiCakaNaPovracilo(ana, marko);
        String url = "/api/nalogi/" + id + "/povracilo/zavrnitev";

        postJson(marko, url, "{\"razlog\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.napake.razlog").value("Razlog vračila je obvezen."));
        postJson(marko, url, "{}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/nalogi/" + id).session(marko))
                .andExpect(jsonPath("$.status").value("CAKA_NA_POVRACILO"));
    }

    @Test
    void zaposleniNeMoreZavrnitiPovracila() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = nalogKiCakaNaPovracilo(ana, marko);

        postJson(ana, "/api/nalogi/" + id + "/povracilo/zavrnitev", RAZLOG).andExpect(status().isForbidden());
    }

    @Test
    void drugPotrjevalecNeMoreZavrnitiPovracila() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        MockHttpSession nina = prijava(NINA);
        long id = nalogKiCakaNaPovracilo(ana, marko);
        String url = "/api/nalogi/" + id + "/povracilo/zavrnitev";

        postJson(nina, url, RAZLOG).andExpect(status().isForbidden());
        mvc.perform(get("/api/nalogi/" + id).session(ana))
                .andExpect(jsonPath("$.status").value("CAKA_NA_POVRACILO"));
    }

    @Test
    void zavrnitevPovracilaVNapacnemStanjuVrne409() throws Exception {
        MockHttpSession ana = prijava(ANA);
        MockHttpSession marko = prijava(MARKO);
        long id = oddajPredlog(ana);
        String url = "/api/nalogi/" + id + "/povracilo/zavrnitev";

        postJson(marko, url, RAZLOG).andExpect(status().isConflict());
        akcija(marko, id, "potrditev").andExpect(status().isOk());
        postJson(marko, url, RAZLOG).andExpect(status().isConflict());
    }

    static String porocilo(String odhod, String vrnitev, String znesek, String besedilo) {
        return "{\"dejanskiOdhod\":\"" + odhod + "\",\"dejanskaVrnitev\":\"" + vrnitev
                + "\",\"znesekStroskov\":" + znesek + ",\"porocilo\":\"" + besedilo + "\"}";
    }
}
