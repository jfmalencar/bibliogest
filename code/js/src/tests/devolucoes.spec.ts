import { expect, test, type Page } from '@playwright/test';

import { entrar } from './entrar';

// Dados de emprestimos.fixtures.ts, iguais aos de R__exemplos.sql.

const abrir = async (page: Page) => {
  await entrar(page, 'bibliotecario');
  await page.getByRole('link', { name: 'Devoluções' }).click();
  await expect(page.getByLabel('Identificador do exemplar')).toBeFocused();
};

const devolver = async (page: Page, exemplar: string) => {
  await page.keyboard.type(exemplar);
  await page.keyboard.press('Enter');
};

test('UC02 o exemplar devolvido fica disponível', async ({ page }) => {
  await abrir(page);
  await devolver(page, '5');

  const avisos = page.getByRole('alert');
  await expect(avisos.first()).toContainText('Devolução registada');
  await expect(avisos.first()).toContainText('Livro do Desassossego');
  await expect(avisos).toHaveCount(2);
  await expect(avisos.last()).toHaveText('O exemplar fica disponível para empréstimo.');
  await expect(page.getByLabel('Identificador do exemplar')).toHaveValue('');
  await expect(page.getByLabel('Identificador do exemplar')).toBeFocused();
});

test('UC02 3a e UC06 devolução atrasada de uma obra reservada', async ({ page }) => {
  await abrir(page);
  await devolver(page, '3');

  await expect(page.getByRole('alert').nth(1)).toHaveText('Devolvido com 5 dias de atraso.');
  await expect(page.getByRole('alert').nth(2)).toHaveText(
    'Coloque o exemplar no local das reservas: ficou atribuído a uma reserva.',
  );
});

test('UC02 4a exemplar danificado, assinalado com o teclado', async ({ page }) => {
  await abrir(page);
  await page.keyboard.type('6');
  await page.keyboard.press('Tab');
  await page.keyboard.press('Tab');
  await expect(page.getByLabel('O exemplar está danificado')).toBeFocused();
  await page.keyboard.press('Space');
  await page.keyboard.press('Shift+Tab');
  await page.keyboard.press('Shift+Tab');
  await page.keyboard.press('Enter');

  await expect(page.getByRole('alert').last()).toHaveText('O exemplar foi enviado para manutenção.');
  await expect(page.getByLabel('O exemplar está danificado')).not.toBeChecked();
});

test('UC02 exemplar sem empréstimo ativo', async ({ page }) => {
  await abrir(page);
  await devolver(page, '1');

  await expect(page.getByRole('alert')).toHaveText('O exemplar não tem nenhum empréstimo por devolver.');
});

test('UC02 o mesmo exemplar não pode ser devolvido duas vezes', async ({ page }) => {
  await abrir(page);
  await devolver(page, '7');
  await expect(page.getByRole('alert').first()).toContainText('Devolução registada');

  await devolver(page, '7');
  await expect(page.getByRole('alert')).toHaveText('O exemplar não tem nenhum empréstimo por devolver.');
});

test('o exemplar devolvido pode voltar a ser emprestado', async ({ page }) => {
  await abrir(page);
  await devolver(page, '8');
  await page.getByRole('link', { name: 'Empréstimos' }).click();
  await expect(page.getByLabel('Número de leitor')).toBeFocused();
  await page.keyboard.type('L000003');
  await page.keyboard.press('Enter');

  await expect(page.getByTestId('requisitante')).toContainText('4 de 5');
  await page.keyboard.type('8');
  await page.keyboard.press('Enter');
  await expect(page.getByRole('alert')).toContainText('Livro do Desassossego');
});
