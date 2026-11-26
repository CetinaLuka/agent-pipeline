import { useState, type FormEvent } from 'react';
import { api, type Uporabnik } from './api';

interface Props {
  obvestilo: string | null;
  obPrijavi: (u: Uporabnik) => void;
}

export default function Prijava({ obvestilo, obPrijavi }: Props) {
  const [email, setEmail] = useState('');
  const [geslo, setGeslo] = useState('');
  const [napaka, setNapaka] = useState<string | null>(null);
  const [posiljanje, setPosiljanje] = useState(false);

  async function oddaj(e: FormEvent) {
    e.preventDefault();
    setNapaka(null);
    setPosiljanje(true);
    try {
      obPrijavi(await api.prijava(email, geslo));
    } catch (err) {
      setNapaka(err instanceof Error ? err.message : 'Prijava ni uspela.');
    } finally {
      setPosiljanje(false);
    }
  }

  return (
    <main className="prijava">
      <h1>Potni nalogi</h1>
      <form onSubmit={oddaj} noValidate>
        <h2>Prijava</h2>
        {obvestilo && <p className="obvestilo">{obvestilo}</p>}
        {napaka && (
          <p className="napaka" role="alert">
            {napaka}
          </p>
        )}
        <label>
          E-pošta
          <input type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          Geslo
          <input
            type="password"
            autoComplete="current-password"
            value={geslo}
            onChange={(e) => setGeslo(e.target.value)}
          />
        </label>
        <button type="submit" disabled={posiljanje}>
          Prijava
        </button>
      </form>
    </main>
  );
}
