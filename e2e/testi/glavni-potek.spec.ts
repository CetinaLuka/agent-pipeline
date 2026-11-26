import { expect, test } from '@playwright/test';
import { ANA, MARKO, lokacija, odjava, oddajPredlog, odpriNalog, prijava, status, vnesiPorocilo } from '../orodja/pomocniki';

// SPEC.md › US-02, US-03, US-04, US-05: celoten glavni potek
test('glavni potek: predlog → potrditev → poročilo → povračilo', async ({ page }) => {
  const kraj = lokacija('Maribor');

  await prijava(page, ANA);
  await oddajPredlog(page, kraj);
  await expect(status(page)).toHaveText('Oddano');
  await odjava(page);

  await prijava(page, MARKO);
  await odpriNalog(page, kraj);
  await page.getByRole('button', { name: 'Potrdi', exact: true }).click();
  await expect(status(page)).toHaveText('Odobreno');
  await odjava(page);

  await prijava(page, ANA);
  await odpriNalog(page, kraj);
  await vnesiPorocilo(page, '42,50', 'Sestanek s stranko je bil uspešen.');
  await expect(status(page)).toHaveText('Čaka na povračilo');
  await odjava(page);

  await prijava(page, MARKO);
  await odpriNalog(page, kraj);
  await expect(page.locator('dl.podrobnosti').last()).toContainText(/42,50\s€/);
  await page.getByRole('button', { name: 'Potrdi povračilo' }).click();
  await expect(status(page)).toHaveText('Povrnjeno');
});
