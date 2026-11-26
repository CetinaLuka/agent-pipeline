import { expect, test } from '@playwright/test';
import { ANA, MARKO, lokacija, odjava, oddajPredlog, odpriNalog, prijava, status } from '../orodja/pomocniki';

// SPEC.md › US-03: zavrnitev predloga je končno stanje
test('zavrnitev predloga: zaposleni vidi status Zavrnjeno', async ({ page }) => {
  const kraj = lokacija('Koper');

  await prijava(page, ANA);
  await oddajPredlog(page, kraj);
  await odjava(page);

  await prijava(page, MARKO);
  await odpriNalog(page, kraj);
  await page.getByRole('button', { name: 'Zavrni', exact: true }).click();
  await expect(status(page)).toHaveText('Zavrnjeno');
  await expect(page.getByRole('button', { name: 'Potrdi', exact: true })).toHaveCount(0);
  await odjava(page);

  await prijava(page, ANA);
  await odpriNalog(page, kraj);
  await expect(status(page)).toHaveText('Zavrnjeno');
  await expect(page.getByRole('button', { name: 'Oddaj dejanske podatke in poročilo' })).toHaveCount(0);
});
