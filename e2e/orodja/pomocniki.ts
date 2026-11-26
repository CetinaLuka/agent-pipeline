import { expect, type Page } from '@playwright/test';

export const GESLO = 'Geslo123!';
export const ANA = { email: 'ana.novak@podjetje.si', ime: 'Ana Novak' };
export const LUKA = { email: 'luka.horvat@podjetje.si', ime: 'Luka Horvat' };
export const MARKO = { email: 'marko.kovac@podjetje.si', ime: 'Marko Kovač' };
export const NINA = { email: 'nina.vidmar@podjetje.si', ime: 'Nina Vidmar' };

type Oseba = { email: string; ime: string };

/** Enolična lokacija, da se testi med seboj ne motijo (baza v testnem okolju se ohranja). */
export function lokacija(oznaka: string): string {
  return `${oznaka} ${Date.now().toString(36)}`;
}

export async function prijava(page: Page, oseba: Oseba) {
  await page.goto('/');
  await page.getByLabel('E-pošta').fill(oseba.email);
  await page.getByLabel('Geslo').fill(GESLO);
  await page.getByRole('button', { name: 'Prijava' }).click();
  await expect(page.locator('.glava-uporabnik')).toContainText(oseba.ime);
}

export async function odjava(page: Page) {
  await page.getByRole('button', { name: 'Odjava' }).click();
  await expect(page.getByRole('heading', { name: 'Prijava' })).toBeVisible();
}

/** Zaposleni odda predlog in vrne številko naloga. */
export async function oddajPredlog(page: Page, kraj: string): Promise<number> {
  await page.getByRole('button', { name: 'Nov predlog' }).click();
  await page.getByLabel('Lokacija').fill(kraj);
  await page.getByLabel('Predvideni čas odhoda').fill('2026-12-01T08:00');
  await page.getByLabel('Predvideni čas vrnitve').fill('2026-12-01T17:00');
  await page.getByLabel('Stroškovno mesto').fill('SM-100');
  await page.getByRole('button', { name: 'Oddaj predlog' }).click();
  const naslov = page.getByRole('heading', { name: /Potni nalog št\. \d+/ });
  await expect(naslov).toBeVisible();
  return Number((await naslov.textContent())!.match(/\d+/)![0]);
}

/** Odpre nalog s podano lokacijo na seznamu. */
export async function odpriNalog(page: Page, kraj: string) {
  await page.getByRole('link', { name: 'Potni nalogi' }).click();
  await page.getByRole('row').filter({ hasText: kraj }).getByRole('button', { name: 'Odpri' }).click();
  await expect(page.getByRole('heading', { name: /Potni nalog št\. \d+/ })).toBeVisible();
}

export async function vnesiPorocilo(page: Page, znesek: string, besedilo: string) {
  await page.getByLabel('Dejanski čas odhoda').fill('2026-12-01T08:15');
  await page.getByLabel('Dejanski čas vrnitve').fill('2026-12-01T18:00');
  await page.getByLabel('Znesek stroškov (EUR)').fill(znesek);
  await page.getByLabel('Poročilo').fill(besedilo);
  await page.getByRole('button', { name: 'Oddaj dejanske podatke in poročilo' }).click();
}

export function status(page: Page) {
  return page.locator('dl.podrobnosti .status').first();
}
