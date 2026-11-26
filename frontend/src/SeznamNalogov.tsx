import { useEffect, useState } from 'react';
import { api, OZNAKE_STATUSA, prikaziCas, type Nalog, type Uporabnik } from './api';

interface Props {
  uporabnik: Uporabnik;
  obOdpri: (id: number) => void;
  obNov: () => void;
}

export default function SeznamNalogov({ uporabnik, obOdpri, obNov }: Props) {
  const [nalogi, setNalogi] = useState<Nalog[] | null>(null);
  const [napaka, setNapaka] = useState<string | null>(null);
  const zaposleni = uporabnik.vloga === 'ZAPOSLENI';

  useEffect(() => {
    api
      .seznam()
      .then(setNalogi)
      .catch((e) => setNapaka(e instanceof Error ? e.message : 'Nalogov ni bilo mogoče naložiti.'));
  }, []);

  return (
    <section>
      <div className="naslov-vrstica">
        <h2>{zaposleni ? 'Moji potni nalogi' : 'Potni nalogi mojih zaposlenih'}</h2>
        {zaposleni && (
          <button type="button" onClick={obNov}>
            Nov predlog
          </button>
        )}
      </div>
      {napaka && <p className="napaka">{napaka}</p>}
      {nalogi === null && !napaka && <p>Nalaganje …</p>}
      {nalogi !== null && nalogi.length === 0 && <p>Ni potnih nalogov.</p>}
      {nalogi !== null && nalogi.length > 0 && (
        <div className="tabela-ovoj">
          <table>
            <thead>
              <tr>
                <th>Št.</th>
                {!zaposleni && <th>Zaposleni</th>}
                <th>Lokacija</th>
                <th>Predvideni odhod</th>
                <th>Predvidena vrnitev</th>
                <th>Stroškovno mesto</th>
                <th>Status</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {nalogi.map((n) => (
                <tr key={n.id}>
                  <td>{n.id}</td>
                  {!zaposleni && <td>{n.avtor}</td>}
                  <td>{n.lokacija}</td>
                  <td>{prikaziCas(n.predvidenOdhod)}</td>
                  <td>{prikaziCas(n.predvidenaVrnitev)}</td>
                  <td>{n.stroskovnoMesto}</td>
                  <td>
                    <span className={`status status-${n.status.toLowerCase()}`}>{OZNAKE_STATUSA[n.status]}</span>
                  </td>
                  <td>
                    <button type="button" className="povezava" onClick={() => obOdpri(n.id)}>
                      Odpri
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
