import type { Page } from '@playwright/test';

export const preencherEntrada = async (page: Page, nomeUtilizador: string, palavraPasse = 'biblioteca') => {
  await page.getByLabel('Nome de utilizador').fill(nomeUtilizador);
  await page.getByLabel('Palavra-passe').fill(palavraPasse);
  await page.keyboard.press('Enter');
};

export const entrar = async (page: Page, nomeUtilizador: string) => {
  await page.goto('/entrar');
  await preencherEntrada(page, nomeUtilizador);
  await page.getByTestId('menu-sessao').waitFor();
};
