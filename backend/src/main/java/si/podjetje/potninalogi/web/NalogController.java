package si.podjetje.potninalogi.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import si.podjetje.potninalogi.dto.NalogDto;
import si.podjetje.potninalogi.dto.PorociloDto;
import si.podjetje.potninalogi.dto.PredlogDto;
import si.podjetje.potninalogi.dto.ZavrnitevPovracilaDto;
import si.podjetje.potninalogi.service.NalogService;
import si.podjetje.potninalogi.service.TrenutniUporabnik;

import java.util.List;

@RestController
@RequestMapping("/api/nalogi")
public class NalogController {

    private final NalogService service;
    private final TrenutniUporabnik trenutni;

    public NalogController(NalogService service, TrenutniUporabnik trenutni) {
        this.service = service;
        this.trenutni = trenutni;
    }

    @GetMapping
    public List<NalogDto> seznam() {
        return service.seznam(trenutni.pridobi());
    }

    @GetMapping("/{id}")
    public NalogDto podrobnosti(@PathVariable Long id) {
        return service.podrobnosti(trenutni.pridobi(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NalogDto oddaj(@RequestBody(required = false) PredlogDto dto) {
        return service.oddajPredlog(trenutni.pridobi(), dto);
    }

    @PostMapping("/{id}/potrditev")
    public NalogDto potrdi(@PathVariable Long id) {
        return service.potrdi(trenutni.pridobi(), id);
    }

    @PostMapping("/{id}/zavrnitev")
    public NalogDto zavrni(@PathVariable Long id) {
        return service.zavrni(trenutni.pridobi(), id);
    }

    @PostMapping("/{id}/porocilo")
    public NalogDto porocilo(@PathVariable Long id, @RequestBody(required = false) PorociloDto dto) {
        return service.vnesiPorocilo(trenutni.pridobi(), id, dto);
    }

    @PostMapping("/{id}/povracilo")
    public NalogDto povracilo(@PathVariable Long id) {
        return service.potrdiPovracilo(trenutni.pridobi(), id);
    }

    @PostMapping("/{id}/povracilo/zavrnitev")
    public NalogDto zavrniPovracilo(@PathVariable Long id,
                                    @RequestBody(required = false) ZavrnitevPovracilaDto dto) {
        return service.zavrniPovracilo(trenutni.pridobi(), id, dto);
    }
}
