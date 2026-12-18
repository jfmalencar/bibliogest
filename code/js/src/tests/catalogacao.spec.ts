import { expect, test, type Page } from '@playwright/test';

import { entrar } from './entrar';

// Dados de catalogo.fixtures.ts: os exemplares existentes vão do 1 ao 16, por isso os novos começam no 17.

const abrir = async (page: Page) => {
  await entrar(page, 'bibliotecario');
  await page.getByRole('link', { name: 'Catalogação' }).click();
  await expect(page.getByLabel('ISBN')).toBeFocused();
};

const verificar = async (page: Page, codigo: string) => {
  await page.keyboard.type(codigo);
  await page.keyboard.press('Enter');
};

const identificadores = (page: Page) => page.getByTestId('exemplar-novo').locator('td:first-child');

test('UC04 cataloga um livro novo com dois exemplares, que aparece no catálogo público', async ({ page }) => {
  await abrir(page);
  await verificar(page, '978-972-0-04959-9');

  await expect(page.getByText('Livro novo, ISBN 9789720049599.')).toBeVisible();
  await page.getByLabel('Título').fill('O Primo Basílio');
  await page.getByLabel('Autor').fill('Eça de Queirós');
  await page.getByLabel('Editora').fill('Porto Editora');
  await page.getByLabel('Ano').fill('2018');
  await page.getByLabel('Categoria').fill('Romance');
  await page.getByLabel('Exemplar 1', { exact: true }).fill('A-05');
  await page.getByRole('button', { name: 'Mais um exemplar' }).click();
  await expect(page.getByLabel('Exemplar 2', { exact: true })).toHaveValue('A-05');
  await expect(page.getByLabel('Exemplar 2', { exact: true })).toBeFocused();
  await page.keyboard.type('A-06');
  await page.getByRole('button', { name: 'Catalogar', exact: true }).click();

  await expect(page.getByRole('alert')).toContainText('Registado no catálogo');
  await expect(identificadores(page)).toHaveText(['17', '18']);
  await expect(page.getByTestId('exemplar-novo').nth(1)).toContainText('A-06');

  // O simulador guarda a obra enquanto a página não for recarregada: a navegação é interna.
  await page.getByRole('link', { name: 'Ver o site público' }).click();
  await page.getByLabel('Pesquisar no catálogo').fill('primo basilio');
  await page.getByLabel('Pesquisar no catálogo').press('Enter');
  await expect(page.getByTestId('resultado')).toHaveCount(1);
  await expect(page.getByTestId('resultado')).toContainText('O Primo Basílio');
  await expect(page.getByTestId('resultado')).toContainText('Há exemplares livres');
});

test('UC04 recusa um ISBN com o dígito de controlo errado', async ({ page }) => {
  await abrir(page);
  await verificar(page, '9789720049576');

  await expect(page.getByRole('alert')).toHaveText('O ISBN não é válido. Confirme os dígitos: o último é de controlo.');
  await expect(page.getByLabel('ISBN')).toBeFocused();
});

test('UC04 4b o livro já registado recebe só novos exemplares', async ({ page }) => {
  await abrir(page);
  await verificar(page, '978-972-0-04957-5');

  await expect(page.getByRole('alert')).toContainText('O livro com o ISBN 9789720049575 já está no catálogo');
  await expect(page.getByTestId('obra-existente')).toContainText('2 exemplares');
  await page.getByRole('button', { name: 'Acrescentar exemplares' }).click();
  await expect(page.getByLabel('Exemplar 1', { exact: true })).toHaveValue('A-01');
  await page.getByRole('button', { name: 'Registar exemplares' }).click();

  await expect(page.getByRole('alert')).toContainText('Os Maias');
  await expect(identificadores(page)).toHaveText(['17']);
});

test('UC04 4a cataloga um número novo da revista a partir do anterior', async ({ page }) => {
  await abrir(page);
  await page.getByLabel('Revista').check();
  await page.getByLabel('ISSN').fill('2182-1356');
  await page.getByLabel('ISSN').press('Enter');

  await expect(page.getByTestId('obra-existente')).toHaveCount(2);
  await expect(page.getByTestId('obra-existente').nth(1)).toContainText('Vol. 3, n.º 2');
  await page.getByRole('button', { name: 'Catalogar um número novo' }).click();

  await expect(page.getByLabel('Título')).toHaveValue('Ciência & Futuro');
  await expect(page.getByLabel('Volume')).toHaveValue('3');
  await page.getByLabel('Número', { exact: true }).fill('2');
  await page.getByLabel('Exemplar 1', { exact: true }).fill('R-01');
  await page.getByRole('button', { name: 'Catalogar', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Esta obra já está no catálogo.');

  await page.getByLabel('Número', { exact: true }).fill('3');
  await page.getByRole('button', { name: 'Catalogar', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Ciência & Futuro · Vol. 3, n.º 3');
});

test('UC04 um exemplar a mais pode ser removido antes de catalogar', async ({ page }) => {
  await abrir(page);
  await verificar(page, '972-0-04957-X');
  await page.getByRole('button', { name: 'Mais um exemplar' }).click();
  await page.getByRole('button', { name: 'Mais um exemplar' }).click();
  await expect(page.getByLabel(/^Exemplar \d$/)).toHaveCount(3);

  await page.getByRole('button', { name: 'Remover o exemplar 2' }).click();
  await expect(page.getByLabel(/^Exemplar \d$/)).toHaveCount(2);
  await expect(page.getByRole('button', { name: 'Remover o exemplar 1' })).toBeEnabled();
});

test('só o bibliotecário cataloga', async ({ page }) => {
  await entrar(page, 'gestor');
  await expect(page.getByRole('link', { name: 'Catalogação' })).toHaveCount(0);

  await page.goto('/backoffice/catalogacao');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sem acesso a esta página');
});
