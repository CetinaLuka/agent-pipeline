import { expect, test } from '@playwright/test';
import { ANA, MARKO, lokacija, odjava, oddajPredlog, odpriNalog, prijava, status, vnesiPorocilo } from '../orodja/pomocniki';

// SPEC.md › US-06: zavrnitev povračila z razlogom
test('zavrnitev povračila: razlog je obvezen, zaposleni popravi in ponovno odda', async ({ page }) => {
  const kraj = lokacija('Novo mesto');

  await prijava(page, ANA);
  await oddajPredlog(page, kraj);
  await odjava(page);

  await prijava(page, MARKO);
  await odpriNalog(page, kraj);
  await page.getByRole('button', { name: 'Potrdi', exact: true }).click();
  await expect(status(page)).toHaveText('Odobreno');
  await odjava(page);

  await prijava(page, ANA);
  await odpriNalog(page, kraj);
  await vnesiPorocilo(page, '120,00', 'Konferenca: kotizacija in parkirnina.');
  await expect(status(page)).toHaveText('Čaka na povračilo');
  await odjava(page);

  // potrjevalec zavrne povračilo - najprej brez razloga, nato z razlogom
  await prijava(page, MARKO);
  await odpriNalog(page, kraj);
  await page.getByRole('button', { name: 'Zavrni povračilo' }).click();
  await expect(page.getByText('Razlog vračila je obvezen.')).toBeVisible();
  await page.getByLabel('Razlog vračila').fill('Manjka račun za parkirnino.');
  await page.getByRole('button', { name: 'Zavrni povračilo' }).click();
  await expect(status(page)).toHaveText('Vrnjeno v popravek');
  await odjava(page);

  // zaposleni vidi razlog, popravi poročilo in ga ponovno odda
  await prijava(page, ANA);
  await odpriNalog(page, kraj);
  await expect(page.getByText('Manjka račun za parkirnino.')).toBeVisible();
  await vnesiPorocilo(page, '135,00', 'Dodan račun za parkirnino.');
  await expect(status(page)).toHaveText('Čaka na povračilo');
});
