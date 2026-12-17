import { expect, test } from '@playwright/test';

import { entrar, preencherEntrada } from './entrar';

const titulo = 'Área de gestão';

for (const [perfil, caminho] of [['requisitante', '/'], ['bibliotecario', '/backoffice'], ['gestor', '/backoffice']]) {
  test(`UC12 ${perfil} entra na sua página inicial`, async ({ page }) => {
    await entrar(page, perfil);
    await expect(page).toHaveURL(caminho);
  });
}

test('UC12 4a credenciais inválidas mostram o erro e permitem repetir', async ({ page }) => {
  await page.goto('/entrar');
  await preencherEntrada(page, 'gestor', 'errada');
  await expect(page.getByRole('alert')).toHaveText('O nome de utilizador ou a palavra-passe não estão corretos.');
  await expect(page.getByLabel('Nome de utilizador')).toHaveValue('gestor');

  await preencherEntrada(page, 'gestor');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(titulo);
});

test('sem sessão, a área de gestão pede para entrar e depois abre', async ({ page }) => {
  await page.goto('/backoffice');
  await expect(page).toHaveURL('/entrar');

  await preencherEntrada(page, 'bibliotecario');
  await expect(page).toHaveURL('/backoffice');
});

test('um requisitante não vê nem abre a área de gestão', async ({ page }) => {
  await entrar(page, 'requisitante');
  await expect(page.getByRole('link', { name: titulo })).toHaveCount(0);

  await page.goto('/backoffice');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sem acesso a esta página');
});

test('sair termina a sessão', async ({ page }) => {
  await entrar(page, 'gestor');
  await page.getByRole('button', { name: 'Sair' }).click();
  await expect(page).toHaveURL('/');

  await page.goto('/backoffice');
  await expect(page).toHaveURL('/entrar');
});
