export type Vloga = 'ZAPOSLENI' | 'POTRJEVALEC';
export type Status = 'ODDANO' | 'ODOBRENO' | 'ZAVRNJENO' | 'CAKA_NA_POVRACILO' | 'VRNJENO_V_POPRAVEK' | 'POVRNJENO';

export interface Uporabnik {
  id: number;
  ime: string;
  priimek: string;
  email: string;
  vloga: Vloga;
}

export interface Nalog {
  id: number;
  avtor: string;
  potrjevalec: string | null;
  lokacija: string;
  predvidenOdhod: string;
  predvidenaVrnitev: string;
  stroskovnoMesto: string;
  status: Status;
  dejanskiOdhod: string | null;
  dejanskaVrnitev: string | null;
  znesekStroskov: number | null;
  porocilo: string | null;
  razlogVracila: string | null;
}

export interface PredlogVnos {
  lokacija: string;
  predvidenOdhod: string;
  predvidenaVrnitev: string;
  stroskovnoMesto: string;
}

export interface PorociloVnos {
  dejanskiOdhod: string;
  dejanskaVrnitev: string;
  znesekStroskov: string;
  porocilo: string;
}

export class ApiNapaka extends Error {
  status: number;
  napake: Record<string, string>;

  constructor(status: number, sporocilo: string, napake?: Record<string, string>) {
    super(sporocilo);
    this.status = status;
    this.napake = napake ?? {};
  }
}

let obNeprijavljen: () => void = () => {};

export function nastaviObNeprijavljen(fn: () => void) {
  obNeprijavljen = fn;
}

async function zahtevek<T>(metoda: string, pot: string, telo?: unknown, preskociOdjavo = false): Promise<T> {
  let odziv: Response;
  try {
    odziv = await fetch(pot, {
      method: metoda,
      credentials: 'same-origin',
      headers: telo !== undefined ? { 'Content-Type': 'application/json' } : undefined,
      body: telo !== undefined ? JSON.stringify(telo) : undefined,
    });
  } catch {
    throw new ApiNapaka(0, 'Strežnik ni dosegljiv. Poskusite znova pozneje.');
  }
  if (odziv.status === 204) {
    return undefined as T;
  }
  const podatki = await odziv.json().catch(() => null);
  if (!odziv.ok) {
    if (odziv.status === 401 && !preskociOdjavo) {
      obNeprijavljen();
    }
    const sporocilo = podatki?.sporocilo ?? privzetoSporocilo(odziv.status);
    throw new ApiNapaka(odziv.status, sporocilo, podatki?.napake);
  }
  return podatki as T;
}

function privzetoSporocilo(status: number): string {
  switch (status) {
    case 400:
      return 'Podatki niso veljavni.';
    case 401:
      return 'Za dostop se morate prijaviti.';
    case 403:
      return 'Za to dejanje nimate pravic.';
    case 404:
      return 'Potni nalog ne obstaja.';
    case 409:
      return 'Dejanje v trenutnem stanju naloga ni dovoljeno.';
    default:
      return 'Prišlo je do nepričakovane napake.';
  }
}

export const api = {
  prijava: (email: string, geslo: string) =>
    zahtevek<Uporabnik>('POST', '/api/auth/login', { email, geslo }, true),
  odjava: () => zahtevek<void>('POST', '/api/auth/logout', undefined, true),
  jaz: () => zahtevek<Uporabnik>('GET', '/api/auth/me', undefined, true),
  seznam: () => zahtevek<Nalog[]>('GET', '/api/nalogi'),
  nalog: (id: number) => zahtevek<Nalog>('GET', `/api/nalogi/${id}`),
  oddajPredlog: (p: PredlogVnos) =>
    zahtevek<Nalog>('POST', '/api/nalogi', {
      lokacija: p.lokacija,
      predvidenOdhod: p.predvidenOdhod || null,
      predvidenaVrnitev: p.predvidenaVrnitev || null,
      stroskovnoMesto: p.stroskovnoMesto,
    }),
  potrdi: (id: number) => zahtevek<Nalog>('POST', `/api/nalogi/${id}/potrditev`),
  zavrni: (id: number) => zahtevek<Nalog>('POST', `/api/nalogi/${id}/zavrnitev`),
  vnesiPorocilo: (id: number, p: PorociloVnos) =>
    zahtevek<Nalog>('POST', `/api/nalogi/${id}/porocilo`, {
      dejanskiOdhod: p.dejanskiOdhod || null,
      dejanskaVrnitev: p.dejanskaVrnitev || null,
      znesekStroskov: p.znesekStroskov.trim() === '' ? null : p.znesekStroskov.trim().replace(',', '.'),
      porocilo: p.porocilo,
    }),
  potrdiPovracilo: (id: number) => zahtevek<Nalog>('POST', `/api/nalogi/${id}/povracilo`),
  zavrniPovracilo: (id: number, razlog: string) =>
    zahtevek<Nalog>('POST', `/api/nalogi/${id}/povracilo/zavrnitev`, { razlog }),
};

export const OZNAKE_STATUSA: Record<Status, string> = {
  ODDANO: 'Oddano',
  ODOBRENO: 'Odobreno',
  ZAVRNJENO: 'Zavrnjeno',
  CAKA_NA_POVRACILO: 'Čaka na povračilo',
  VRNJENO_V_POPRAVEK: 'Vrnjeno v popravek',
  POVRNJENO: 'Povrnjeno',
};

export const OZNAKE_VLOGE: Record<Vloga, string> = {
  ZAPOSLENI: 'Zaposleni',
  POTRJEVALEC: 'Potrjevalec',
};

const formatDatuma = new Intl.DateTimeFormat('sl-SI', {
  day: 'numeric',
  month: 'numeric',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});

export function prikaziCas(vrednost: string | null): string {
  if (!vrednost) return '–';
  const d = new Date(vrednost);
  return Number.isNaN(d.getTime()) ? vrednost : formatDatuma.format(d);
}

const formatZneska = new Intl.NumberFormat('sl-SI', { style: 'currency', currency: 'EUR' });

export function prikaziZnesek(vrednost: number | null): string {
  return vrednost == null ? '–' : formatZneska.format(vrednost);
}
