import { expect, test } from '@playwright/test';
import { ANA, GESLO, NINA, lokacija, odjava, oddajPredlog, prijava } from '../orodja/pomocniki';

// SPEC.md › US-01: prijava
test('napačno geslo prikaže slovensko sporočilo', async ({ page }) => {
  await page.goto('/');
  await page.getByLabel('E-pošta').fill(ANA.email);
  await page.getByLabel('Geslo').fill(GESLO + 'x');
  await page.getByRole('button', { name: 'Prijava' }).click();
  await expect(page.getByRole('alert')).toHaveText('Napačna e-pošta ali geslo.');
});

// SPEC.md › Pravila dostopa: potrjevalec vidi samo naloge sebi dodeljenih zaposlenih
test('tuj potrjevalec ne vidi naloga na svojem seznamu', async ({ page }) => {
  const kraj = lokacija('Celje');

  await prijava(page, ANA);
  await oddajPredlog(page, kraj);
  await odjava(page);

  await prijava(page, NINA);
  await expect(page.getByRole('heading', { name: 'Potni nalogi mojih zaposlenih' })).toBeVisible();
  await expect(page.getByRole('row').filter({ hasText: kraj })).toHaveCount(0);
});
