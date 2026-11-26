import type { ReactNode } from 'react';

interface Props {
  oznaka: string;
  napaka?: string;
  children: ReactNode;
}

export default function Polje({ oznaka, napaka, children }: Props) {
  return (
    <label className={napaka ? 'polje polje-napaka' : 'polje'}>
      {oznaka}
      {children}
      {napaka && <span className="napaka-polja">{napaka}</span>}
    </label>
  );
}
