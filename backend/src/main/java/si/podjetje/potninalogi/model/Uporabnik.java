package si.podjetje.potninalogi.model;

import jakarta.persistence.*;

@Entity
@Table(name = "uporabnik")
public class Uporabnik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ime;

    @Column(nullable = false)
    private String priimek;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String gesloHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Vloga vloga;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "potrjevalec_id")
    private Uporabnik potrjevalec;

    protected Uporabnik() {
    }

    public Uporabnik(String ime, String priimek, String email, String gesloHash, Vloga vloga, Uporabnik potrjevalec) {
        this.ime = ime;
        this.priimek = priimek;
        this.email = email;
        this.gesloHash = gesloHash;
        this.vloga = vloga;
        this.potrjevalec = potrjevalec;
    }

    public Long getId() { return id; }
    public String getIme() { return ime; }
    public String getPriimek() { return priimek; }
    public String getEmail() { return email; }
    public String getGesloHash() { return gesloHash; }
    public Vloga getVloga() { return vloga; }
    public Uporabnik getPotrjevalec() { return potrjevalec; }
    public String getPolnoIme() { return ime + " " + priimek; }
}
