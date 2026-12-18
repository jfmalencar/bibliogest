import { expect, test, type Page } from '@playwright/test';

import { entrar } from './entrar';

// Dados de emprestimos.fixtures.ts, iguais aos de R__exemplos.sql.

const abrir = async (page: Page) => {
  await entrar(page, 'bibliotecario');
  await page.getByRole('link', { name: 'Empréstimos' }).click();
  await expect(page.getByLabel('Número de leitor')).toBeFocused();
};

/** Escreve num campo já focado e confirma com Enter, como faz um bibliotecário ao balcão. */
const teclar = async (page: Page, texto: string) => {
  await page.keyboard.type(texto);
  await page.keyboard.press('Enter');
};

test('UC01 regista um empréstimo só com o teclado (RS03)', async ({ page }) => {
  await abrir(page);
  await teclar(page, 'L000001');

  await expect(page.getByTestId('requisitante')).toContainText('Rita Requisitante');
  await expect(page.getByTestId('requisitante')).toContainText('1 de 5 empréstimos ativos');
  await expect(page.getByLabel('Identificador do exemplar')).toBeFocused();

  await teclar(page, '1');
  await expect(page.getByRole('alert')).toContainText('Empréstimo registado');
  await expect(page.getByRole('alert')).toContainText('Os Maias. Devolver até');
  await expect(page.getByTestId('requisitante')).toContainText('2 de 5');

  // O campo fica pronto para o exemplar seguinte do mesmo requisitante.
  await expect(page.getByLabel('Identificador do exemplar')).toBeFocused();
  await teclar(page, '2');
  await expect(page.getByTestId('requisitante')).toContainText('3 de 5');
});

test('UC01 o titular levanta o exemplar reservado para si', async ({ page }) => {
  await abrir(page);
  await teclar(page, 'L000001');
  await teclar(page, '4');

  await expect(page.getByRole('alert')).toContainText('A Cidade e as Serras');
});

test('UC01 3a conta suspensa', async ({ page }) => {
  await abrir(page);
  await teclar(page, 'L000002');

  await expect(page.getByRole('alert')).toHaveText('A conta do requisitante está suspensa. Não pode levar exemplares.');
  await expect(page.getByTestId('requisitante')).toHaveCount(0);
  await expect(page.getByLabel('Número de leitor')).toBeFocused();
});

test('UC01 número de leitor desconhecido', async ({ page }) => {
  await abrir(page);
  await teclar(page, 'L999999');

  await expect(page.getByRole('alert')).toHaveText('Não existe nenhum requisitante com esse número de leitor.');
});

for (const [cenario, exemplar, mensagem] of [
  ['5a exemplar emprestado', '3', 'O exemplar não está disponível para empréstimo.'],
  ['5a exemplar inexistente', '999', 'Não existe nenhum exemplar com esse identificador.'],
  ['identificador que não é um número', 'abc', 'O identificador do exemplar é um número.'],
]) {
  test(`UC01 ${cenario}`, async ({ page }) => {
    await abrir(page);
    await teclar(page, 'L000001');
    await teclar(page, exemplar);

    await expect(page.getByRole('alert')).toHaveText(mensagem);
    await expect(page.getByTestId('requisitante')).toContainText('1 de 5');
  });
}

test('UC01 5a exemplar reservado para outro requisitante', async ({ page }) => {
  await abrir(page);
  await teclar(page, 'L000003');
  await teclar(page, '4');

  await expect(page.getByRole('alert')).toHaveText('O exemplar está reservado para outro requisitante.');
});

test('UC01 5b limite de empréstimos atingido', async ({ page }) => {
  await abrir(page);
  await teclar(page, 'L000003');
  await expect(page.getByTestId('requisitante')).toContainText('5 de 5');
  await teclar(page, '10');

  await expect(page.getByRole('alert')).toHaveText('O requisitante atingiu o limite de empréstimos.');
});

test('Esc volta ao número de leitor para atender outra pessoa', async ({ page }) => {
  await abrir(page);
  await teclar(page, 'L000001');
  await page.keyboard.press('Escape');

  await expect(page.getByTestId('requisitante')).toHaveCount(0);
  await expect(page.getByLabel('Número de leitor')).toBeFocused();
  await page.keyboard.press('Control+A');
  await teclar(page, 'L000003');
  await expect(page.getByTestId('requisitante')).toContainText('Lia Limite');
});

test('RS02 a confirmação aparece no idioma escolhido', async ({ page }) => {
  await abrir(page);
  await page.getByTestId('seletor-idioma').selectOption('en');
  await page.getByLabel('Reader number').fill('L000001');
  await page.keyboard.press('Enter');
  await teclar(page, '1');

  await expect(page.getByRole('alert')).toContainText('Os Maias. Return by');
});

test('só o bibliotecário regista empréstimos e devoluções', async ({ page }) => {
  await entrar(page, 'gestor');
  await expect(page.getByRole('link', { name: 'Empréstimos' })).toHaveCount(0);

  for (const caminho of ['/backoffice/emprestimos', '/backoffice/devolucoes']) {
    await page.goto(caminho);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sem acesso a esta página');
  }
});
