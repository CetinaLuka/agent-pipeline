import { useCallback, useEffect, useState } from 'react';
import { api, ApiNapaka, nastaviObNeprijavljen, OZNAKE_VLOGE, type Uporabnik } from './api';
import Prijava from './Prijava';
import SeznamNalogov from './SeznamNalogov';
import NovPredlog from './NovPredlog';
import PodrobnostiNaloga from './PodrobnostiNaloga';

type Pogled = { vrsta: 'seznam' } | { vrsta: 'nov' } | { vrsta: 'nalog'; id: number };

export default function App() {
  const [uporabnik, setUporabnik] = useState<Uporabnik | null>(null);
  const [nalaganje, setNalaganje] = useState(true);
  const [pogled, setPogled] = useState<Pogled>({ vrsta: 'seznam' });
  const [obvestilo, setObvestilo] = useState<string | null>(null);

  const ponastavi = useCallback(() => {
    setUporabnik(null);
    setPogled({ vrsta: 'seznam' });
  }, []);

  useEffect(() => {
    nastaviObNeprijavljen(() => {
      ponastavi();
      setObvestilo('Vaša seja je potekla. Prosimo, prijavite se znova.');
    });
    api
      .jaz()
      .then(setUporabnik)
      .catch((e) => {
        if (!(e instanceof ApiNapaka) || e.status !== 401) {
          setObvestilo(e instanceof Error ? e.message : 'Prišlo je do nepričakovane napake.');
        }
      })
      .finally(() => setNalaganje(false));
  }, [ponastavi]);

  async function odjava() {
    try {
      await api.odjava();
    } finally {
      ponastavi();
      setObvestilo(null);
    }
  }

  if (nalaganje) {
    return <p className="vsebina">Nalaganje …</p>;
  }

  if (!uporabnik) {
    return (
      <Prijava
        obvestilo={obvestilo}
        obPrijavi={(u) => {
          setObvestilo(null);
          setUporabnik(u);
        }}
      />
    );
  }

  return (
    <>
      <header className="glava">
        <h1>
          <a
            href="#"
            onClick={(e) => {
              e.preventDefault();
              setPogled({ vrsta: 'seznam' });
            }}
          >
            Potni nalogi
          </a>
        </h1>
        <div className="glava-uporabnik">
          <span>
            {uporabnik.ime} {uporabnik.priimek} · {OZNAKE_VLOGE[uporabnik.vloga]}
          </span>
          <button type="button" onClick={odjava}>
            Odjava
          </button>
        </div>
      </header>
      <main className="vsebina">
        {pogled.vrsta === 'seznam' && (
          <SeznamNalogov
            uporabnik={uporabnik}
            obOdpri={(id) => setPogled({ vrsta: 'nalog', id })}
            obNov={() => setPogled({ vrsta: 'nov' })}
          />
        )}
        {pogled.vrsta === 'nov' && uporabnik.vloga === 'ZAPOSLENI' && (
          <NovPredlog
            obPreklic={() => setPogled({ vrsta: 'seznam' })}
            obOddaji={(n) => setPogled({ vrsta: 'nalog', id: n.id })}
          />
        )}
        {pogled.vrsta === 'nalog' && (
          <PodrobnostiNaloga
            id={pogled.id}
            uporabnik={uporabnik}
            obNazaj={() => setPogled({ vrsta: 'seznam' })}
          />
        )}
      </main>
    </>
  );
}
