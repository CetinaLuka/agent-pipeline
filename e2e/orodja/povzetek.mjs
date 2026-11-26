// Iz Playwright JSON poročila naredi kratek povzetek v markdownu, ki ga prebere človek ali agent.
// Uporaba: node orodja/povzetek.mjs rezultati/rezultati.json [povzetek.md] [posnetki.txt]
import fs from 'node:fs';
import path from 'node:path';

const [vhod = 'rezultati/rezultati.json', izhod = 'rezultati/povzetek.md', seznamPosnetkov = 'rezultati/posnetki.txt'] =
  process.argv.slice(2);
const brezAnsi = (s) => (s ?? '').replace(/\u001b\[[0-9;]*m/g, '');

const porocilo = JSON.parse(fs.readFileSync(vhod, 'utf8'));
const testi = [];
const obisci = (suite, pot = []) => {
  for (const s of suite.suites ?? []) obisci(s, [...pot, s.title].filter(Boolean));
  for (const spec of suite.specs ?? []) {
    for (const t of spec.tests ?? []) {
      const r = t.results.at(-1) ?? {};
      const napake = (r.errors ?? []).length ? r.errors : r.error ? [r.error] : [];
      // najbolj povedna je napaka, ki ima mesto v kodi testa (ne splošni »timeout«)
      const napaka = napake.find((e) => e.location) ?? napake[0];
      testi.push({ naslov: spec.title, datoteka: spec.file, vrstica: spec.line, status: r.status ?? t.status,
        napaka, priloge: r.attachments ?? [] });
    }
  }
};
for (const s of porocilo.suites ?? []) obisci(s);

const padli = testi.filter((t) => !['passed', 'skipped'].includes(t.status));
const vrstice = [];
vrstice.push(`### Funkcijski testi: ${testi.length - padli.length}/${testi.length} uspešnih`);
const posnetki = [];
if (padli.length === 0) {
  vrstice.push('', 'Vsi scenariji iz SPEC.md so v brskalniku uspeli.');
} else {
  for (const t of padli) {
    vrstice.push('', `#### ✗ ${t.naslov}`, `Datoteka: \`e2e/testi/${t.datoteka}:${t.vrstica}\``);
    const sporocilo = brezAnsi(t.napaka?.message).split('\n').filter(Boolean).slice(0, 14).join('\n');
    if (sporocilo) vrstice.push('', '```text', sporocilo, '```');
    const mesto = t.napaka?.location;
    if (mesto) vrstice.push(`Mesto napake: \`${path.relative(process.cwd(), mesto.file)}:${mesto.line}\``);
    for (const p of t.priloge) {
      if (p.contentType === 'image/png' && p.path) posnetki.push(p.path);
    }
  }
}
fs.mkdirSync(path.dirname(izhod), { recursive: true });
fs.writeFileSync(izhod, vrstice.join('\n') + '\n');
fs.writeFileSync(seznamPosnetkov, posnetki.join('\n') + (posnetki.length ? '\n' : ''));
console.log(vrstice.join('\n'));
