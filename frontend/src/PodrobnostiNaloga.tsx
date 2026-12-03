import { useEffect, useState, type FormEvent } from 'react';
import {
  api,
  ApiNapaka,
  OZNAKE_STATUSA,
  prikaziCas,
  prikaziZnesek,
  type Nalog,
  type PorociloVnos,
  type Uporabnik,
} from './api';
import Polje from './Polje';

interface Props {
  id: number;
  uporabnik: Uporabnik;
  obNazaj: () => void;
}

const PRAZNO_POROCILO: PorociloVnos = { dejanskiOdhod: '', dejanskaVrnitev: '', znesekStroskov: '', porocilo: '' };

export default function PodrobnostiNaloga({ id, uporabnik, obNazaj }: Props) {
  const [nalog, setNalog] = useState<Nalog | null>(null);
  const [napaka, setNapaka] = useState<string | null>(null);
  const [uspeh, setUspeh] = useState<string | null>(null);
  const [posiljanje, setPosiljanje] = useState(false);
  const [porocilo, setPorocilo] = useState<PorociloVnos>(PRAZNO_POROCILO);
  const [razlog, setRazlog] = useState('');
  const [napakePolj, setNapakePolj] = useState<Record<string, string>>({});

  useEffect(() => {
    api
      .nalog(id)
      .then(setNalog)
      .catch((e) => setNapaka(e instanceof Error ? e.message : 'Naloga ni bilo mogoče naložiti.'));
  }, [id]);

  async function izvedi(dejanje: () => Promise<Nalog>, sporociloUspeha: string) {
    setNapaka(null);
    setUspeh(null);
    setNapakePolj({});
    setPosiljanje(true);
    try {
      setNalog(await dejanje());
      setUspeh(sporociloUspeha);
    } catch (err) {
      setNapaka(err instanceof Error ? err.message : 'Dejanje ni uspelo.');
      if (err instanceof ApiNapaka) {
        setNapakePolj(err.napake);
        if (err.status === 409 || err.status === 403) {
          api.nalog(id).then(setNalog).catch(() => {});
        }
      }
    } finally {
      setPosiljanje(false);
    }
  }

  function oddajPorocilo(e: FormEvent) {
    e.preventDefault();
    izvedi(() => api.vnesiPorocilo(id, porocilo), 'Dejanski podatki in poročilo so oddani.');
  }

  const nastavi = (polje: keyof PorociloVnos) => (e: { target: { value: string } }) =>
    setPorocilo((v) => ({ ...v, [polje]: e.target.value }));

  const potrjevalec = uporabnik.vloga === 'POTRJEVALEC';
  const zaposleni = uporabnik.vloga === 'ZAPOSLENI';

  return (
    <section>
      <button type="button" className="povezava" onClick={obNazaj}>
        ← Nazaj na seznam
      </button>
      {nalog && <h2>Potni nalog št. {nalog.id}</h2>}
      {napaka && (
        <p className="napaka" role="alert">
          {napaka}
        </p>
      )}
      {uspeh && <p className="uspeh">{uspeh}</p>}
      {!nalog && !napaka && <p>Nalaganje …</p>}
      {nalog && (
        <>
          <dl className="podrobnosti">
            <dt>Status</dt>
            <dd>
              <span className={`status status-${nalog.status.toLowerCase()}`}>{OZNAKE_STATUSA[nalog.status]}</span>
            </dd>
            <dt>Zaposleni</dt>
            <dd>{nalog.avtor}</dd>
            <dt>Potrjevalec</dt>
            <dd>{nalog.potrjevalec ?? '–'}</dd>
            <dt>Lokacija</dt>
            <dd>{nalog.lokacija}</dd>
            <dt>Stroškovno mesto</dt>
            <dd>{nalog.stroskovnoMesto}</dd>
            <dt>Predvideni čas odhoda</dt>
            <dd>{prikaziCas(nalog.predvidenOdhod)}</dd>
            <dt>Predvideni čas vrnitve</dt>
            <dd>{prikaziCas(nalog.predvidenaVrnitev)}</dd>
          </dl>

          {nalog.status === 'VRNJENO_V_POPRAVEK' && nalog.razlogVracila && (
            <p className="razlog-vracila">
              <strong>Razlog vračila:</strong> {nalog.razlogVracila}
            </p>
          )}

          {nalog.porocilo !== null && (
            <>
              <h3>Dejanski podatki in poročilo</h3>
              <dl className="podrobnosti">
                <dt>Dejanski čas odhoda</dt>
                <dd>{prikaziCas(nalog.dejanskiOdhod)}</dd>
                <dt>Dejanski čas vrnitve</dt>
                <dd>{prikaziCas(nalog.dejanskaVrnitev)}</dd>
                <dt>Znesek stroškov</dt>
                <dd>{prikaziZnesek(nalog.znesekStroskov)}</dd>
                <dt>Poročilo</dt>
                <dd className="porocilo">{nalog.porocilo}</dd>
              </dl>
            </>
          )}

          {potrjevalec && nalog.status === 'ODDANO' && (
            <div className="gumbi">
              <button
                type="button"
                disabled={posiljanje}
                onClick={() => izvedi(() => api.potrdi(id), 'Predlog je potrjen.')}
              >
                Potrdi
              </button>
              <button
                type="button"
                className="nevarno"
                disabled={posiljanje}
                onClick={() => izvedi(() => api.zavrni(id), 'Predlog je zavrnjen.')}
              >
                Zavrni
              </button>
            </div>
          )}

          {potrjevalec && nalog.status === 'CAKA_NA_POVRACILO' && (
            <div className="obrazec">
              <div className="gumbi">
                <button
                  type="button"
                  disabled={posiljanje}
                  onClick={() => izvedi(() => api.potrdiPovracilo(id), 'Povračilo stroškov je potrjeno.')}
                >
                  Potrdi povračilo
                </button>
              </div>
              <h3>Zavrnitev povračila</h3>
              <Polje oznaka="Razlog vračila" napaka={napakePolj.razlog}>
                <textarea rows={3} value={razlog} onChange={(e) => setRazlog(e.target.value)} maxLength={1000} />
              </Polje>
              <div className="gumbi">
                <button
                  type="button"
                  className="nevarno"
                  disabled={posiljanje}
                  onClick={() => izvedi(() => api.zavrniPovracilo(id, razlog), 'Povračilo je vrnjeno v popravek.')}
                >
                  Zavrni povračilo
                </button>
              </div>
            </div>
          )}

          {zaposleni && (nalog.status === 'ODOBRENO' || nalog.status === 'VRNJENO_V_POPRAVEK') && (
            <form className="obrazec" onSubmit={oddajPorocilo} noValidate>
              <h3>Vnos dejanskih podatkov in poročila</h3>
              <Polje oznaka="Dejanski čas odhoda" napaka={napakePolj.dejanskiOdhod}>
                <input type="datetime-local" value={porocilo.dejanskiOdhod} onChange={nastavi('dejanskiOdhod')} />
              </Polje>
              <Polje oznaka="Dejanski čas vrnitve" napaka={napakePolj.dejanskaVrnitev}>
                <input
                  type="datetime-local"
                  value={porocilo.dejanskaVrnitev}
                  onChange={nastavi('dejanskaVrnitev')}
                />
              </Polje>
              <Polje oznaka="Znesek stroškov (EUR)" napaka={napakePolj.znesekStroskov}>
                <input
                  type="text"
                  inputMode="decimal"
                  placeholder="npr. 42,50"
                  value={porocilo.znesekStroskov}
                  onChange={nastavi('znesekStroskov')}
                />
              </Polje>
              <Polje oznaka="Poročilo" napaka={napakePolj.porocilo}>
                <textarea rows={6} value={porocilo.porocilo} onChange={nastavi('porocilo')} maxLength={5000} />
              </Polje>
              <div className="gumbi">
                <button type="submit" disabled={posiljanje}>
                  Oddaj dejanske podatke in poročilo
                </button>
              </div>
            </form>
          )}
        </>
      )}
    </section>
  );
}
