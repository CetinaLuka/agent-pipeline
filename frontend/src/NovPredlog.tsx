import { useState, type FormEvent } from 'react';
import { api, ApiNapaka, type Nalog, type PredlogVnos } from './api';
import Polje from './Polje';

interface Props {
  obPreklic: () => void;
  obOddaji: (n: Nalog) => void;
}

const PRAZEN: PredlogVnos = { lokacija: '', predvidenOdhod: '', predvidenaVrnitev: '', stroskovnoMesto: '' };

export default function NovPredlog({ obPreklic, obOddaji }: Props) {
  const [vnos, setVnos] = useState<PredlogVnos>(PRAZEN);
  const [napaka, setNapaka] = useState<string | null>(null);
  const [napakePolj, setNapakePolj] = useState<Record<string, string>>({});
  const [posiljanje, setPosiljanje] = useState(false);

  const nastavi = (polje: keyof PredlogVnos) => (e: { target: { value: string } }) =>
    setVnos((v) => ({ ...v, [polje]: e.target.value }));

  async function oddaj(e: FormEvent) {
    e.preventDefault();
    setNapaka(null);
    setNapakePolj({});
    setPosiljanje(true);
    try {
      obOddaji(await api.oddajPredlog(vnos));
    } catch (err) {
      setNapaka(err instanceof Error ? err.message : 'Oddaja ni uspela.');
      if (err instanceof ApiNapaka) setNapakePolj(err.napake);
    } finally {
      setPosiljanje(false);
    }
  }

  return (
    <section>
      <h2>Nov predlog potnega naloga</h2>
      <form className="obrazec" onSubmit={oddaj} noValidate>
        {napaka && (
          <p className="napaka" role="alert">
            {napaka}
          </p>
        )}
        <Polje oznaka="Lokacija" napaka={napakePolj.lokacija}>
          <input type="text" value={vnos.lokacija} onChange={nastavi('lokacija')} maxLength={200} />
        </Polje>
        <Polje oznaka="Predvideni čas odhoda" napaka={napakePolj.predvidenOdhod}>
          <input type="datetime-local" value={vnos.predvidenOdhod} onChange={nastavi('predvidenOdhod')} />
        </Polje>
        <Polje oznaka="Predvideni čas vrnitve" napaka={napakePolj.predvidenaVrnitev}>
          <input type="datetime-local" value={vnos.predvidenaVrnitev} onChange={nastavi('predvidenaVrnitev')} />
        </Polje>
        <Polje oznaka="Stroškovno mesto" napaka={napakePolj.stroskovnoMesto}>
          <input type="text" value={vnos.stroskovnoMesto} onChange={nastavi('stroskovnoMesto')} maxLength={100} />
        </Polje>
        <div className="gumbi">
          <button type="submit" disabled={posiljanje}>
            Oddaj predlog
          </button>
          <button type="button" className="sekundarni" onClick={obPreklic}>
            Prekliči
          </button>
        </div>
      </form>
    </section>
  );
}
