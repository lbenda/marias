import { test, expect } from '@playwright/test';

test('only legal cards can be discarded to the talon in a trump game', async ({ page }) => {
  await page.goto('/');
  await page.getByLabel('Game seed').fill('1');
  await page.getByRole('button', { name: 'Create Game' }).click();
  await expect(page).toHaveURL(/\/game\/.+/);

  const player = page.getByLabel('Playing as:');
  for (const id of ['p2', 'p3']) {
    await page.getByLabel('Join as:').fill(id);
    await page.getByRole('button', { name: 'Join', exact: true }).click();
    await expect(player).toHaveValue(id);
  }
  await page.getByLabel('Auto-switch to active player').check();
  await expect(player).toHaveValue('p1');
  await page.getByRole('button', { name: 'TOP', exact: true }).click();
  await expect(player).toHaveValue('p3');

  const hand = page.getByRole('heading', { name: /p3's hand/ }).locator('..');
  const cards = hand.locator('[title]:not([title="Face down"])');
  await expect(cards).toHaveCount(7);
  await cards.first().click();
  await expect(page.getByText('talon Selection', { exact: true })).toBeVisible();
  await expect(page.getByText(/Aces and tens cannot be discarded/)).toBeVisible();
  await expect(cards).toHaveCount(11);

  const aces = hand.locator('[title^="A of"]');
  const tens = hand.locator('[title^="10 of"]');
  await aces.first().click();
  await tens.first().click();
  await expect(cards).toHaveCount(11);
  await expect(page.getByText('talon Selection', { exact: true })).toBeVisible();
  const legalCards = hand.locator('[title]:not([title="Face down"]):not([title^="A of"]):not([title^="10 of"])');
  await legalCards.nth(0).click();
  await legalCards.nth(1).click();
  await expect(player).toHaveValue('p1');
  await expect(page.getByRole('button', { name: 'ACCEPT', exact: true })).toBeVisible();
});

test('discarding the trump seven disables Seven declarations', async ({ page }) => {
  await page.goto('/');
  await page.getByLabel('Game seed').fill('1');
  await page.getByRole('button', { name: 'Create Game' }).click();
  await expect(page).toHaveURL(/\/game\/.+/);

  const player = page.getByLabel('Playing as:');
  for (const id of ['p2', 'p3']) {
    await page.getByLabel('Join as:').fill(id);
    await page.getByRole('button', { name: 'Join', exact: true }).click();
    await expect(player).toHaveValue(id);
  }
  await page.getByLabel('Auto-switch to active player').check();
  await page.getByRole('button', { name: 'TOP', exact: true }).click();
  await expect(player).toHaveValue('p3');
  const hand = page.getByRole('heading', { name: /p3's hand/ }).locator('..');
  await hand.getByTitle('10 of spades', { exact: true }).click();
  await expect(page.getByText('talon Selection', { exact: true })).toBeVisible();
  await expect(hand.locator('[title]:not([title="Face down"])')).toHaveCount(11);
  await hand.getByTitle('7 of spades', { exact: true }).click();
  await expect(page.getByText('7♠', { exact: true })).toBeVisible();
  await hand.getByTitle('9 of hearts', { exact: true }).click();

  for (const id of ['p1', 'p2']) {
    await expect(player).toHaveValue(id);
    await page.getByRole('button', { name: 'ACCEPT', exact: true }).click();
  }
  await expect(player).toHaveValue('p3');
  await expect(page.getByText('To announce Seven, you must hold the trump seven.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'SEVEN', exact: true })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'HUNDRED_SEVEN', exact: true })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'HUNDRED', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'NOTHING', exact: true }).click();
  await expect(player).toHaveValue('p1');
  await expect(page.getByRole('button', { name: 'DECLARE_SEVEN', exact: true })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'PASS', exact: true })).toBeVisible();
});
