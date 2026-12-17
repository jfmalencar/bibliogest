import { expect, test } from '@playwright/test';

import { entrar } from './entrar';
import translations from '../assets/translations.json' with { type: 'json' };

test('a página inicial abre em português e mostra o estado do serviço', async ({ page }) => {
  await page.goto('/');

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Biblioteca');
  await expect(page.getByTestId('estado-servico')).toHaveText('Serviço disponível');
});

test('RS02 mudar de idioma mantém a página e a escolha', async ({ page }) => {
  await entrar(page, 'gestor');
  await page.getByTestId('seletor-idioma').selectOption('en');

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Management area');
  await expect(page).toHaveURL('/backoffice');
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');

  await page.reload();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Management area');
});

test('RS02 as duas línguas têm as mesmas chaves', () => {
  expect(Object.keys(translations.en).sort()).toEqual(Object.keys(translations.pt).sort());
});

test('um endereço desconhecido mostra a página de erro', async ({ page }) => {
  await entrar(page, 'gestor');
  for (const caminho of ['/nao-existe', '/backoffice/nao-existe']) {
    await page.goto(caminho);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Página não encontrada');
  }
});

for (const largura of [360, 768, 1920]) {
  test(`RS01 sem deslocamento horizontal a ${largura} px`, async ({ page }) => {
    await page.setViewportSize({ width: largura, height: 800 });
    await entrar(page, 'gestor');
    for (const caminho of ['/', '/backoffice']) {
      await page.goto(caminho);
      await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
      const excesso = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
      expect(excesso).toBeLessThanOrEqual(0);
    }
  });
}
