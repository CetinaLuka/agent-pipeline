package si.podjetje.potninalogi.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "potni_nalog")
public class PotniNalog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "avtor_id", nullable = false)
    private Uporabnik avtor;

    @Column(nullable = false)
    private String lokacija;

    @Column(nullable = false)
    private LocalDateTime predvidenOdhod;

    @Column(nullable = false)
    private LocalDateTime predvidenaVrnitev;

    @Column(nullable = false)
    private String stroskovnoMesto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private StatusNaloga status;

    private LocalDateTime dejanskiOdhod;

    private LocalDateTime dejanskaVrnitev;

    @Column(precision = 12, scale = 2)
    private BigDecimal znesekStroskov;

    @Column(length = 5000)
    private String porocilo;

    @Column(length = 1000)
    private String razlogVracila;

    @Column(nullable = false)
    private LocalDateTime ustvarjeno;

    protected PotniNalog() {
    }

    public PotniNalog(Uporabnik avtor, String lokacija, LocalDateTime predvidenOdhod,
                      LocalDateTime predvidenaVrnitev, String stroskovnoMesto) {
        this.avtor = avtor;
        this.lokacija = lokacija;
        this.predvidenOdhod = predvidenOdhod;
        this.predvidenaVrnitev = predvidenaVrnitev;
        this.stroskovnoMesto = stroskovnoMesto;
        this.status = StatusNaloga.ODDANO;
        this.ustvarjeno = LocalDateTime.now();
    }

    public void vnesiDejanskePodatke(LocalDateTime odhod, LocalDateTime vrnitev, BigDecimal znesek, String porocilo) {
        this.dejanskiOdhod = odhod;
        this.dejanskaVrnitev = vrnitev;
        this.znesekStroskov = znesek;
        this.porocilo = porocilo;
    }

    public void vrniVPopravek(String razlog) {
        this.razlogVracila = razlog;
        this.status = StatusNaloga.VRNJENO_V_POPRAVEK;
    }

    public void setStatus(StatusNaloga status) { this.status = status; }

    public Long getId() { return id; }
    public Uporabnik getAvtor() { return avtor; }
    public String getLokacija() { return lokacija; }
    public LocalDateTime getPredvidenOdhod() { return predvidenOdhod; }
    public LocalDateTime getPredvidenaVrnitev() { return predvidenaVrnitev; }
    public String getStroskovnoMesto() { return stroskovnoMesto; }
    public StatusNaloga getStatus() { return status; }
    public LocalDateTime getDejanskiOdhod() { return dejanskiOdhod; }
    public LocalDateTime getDejanskaVrnitev() { return dejanskaVrnitev; }
    public BigDecimal getZnesekStroskov() { return znesekStroskov; }
    public String getPorocilo() { return porocilo; }
    public String getRazlogVracila() { return razlogVracila; }
    public LocalDateTime getUstvarjeno() { return ustvarjeno; }
}
