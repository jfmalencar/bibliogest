import { expect, test, type Page } from '@playwright/test';

import { entrar } from './entrar';

// Exemplares de emprestimos.fixtures.ts, iguais aos de R__exemplos.sql: 1 e 2 disponíveis, 3 emprestado
// (a obra tem uma reserva da Lia), 4 reservado, 13 em manutenção e danificado.

const abrir = async (page: Page) => {
  await entrar(page, 'bibliotecario');
  await page.getByRole('link', { name: 'Exemplares' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Estado dos exemplares');
  await expect(page.getByLabel('Identificador do exemplar')).toBeFocused();
};

const procurar = async (page: Page, id: string) => {
  await page.getByLabel('Identificador do exemplar').fill(id);
  await page.getByLabel('Identificador do exemplar').press('Enter');
  await expect(page.getByTestId('ficha-exemplar')).toBeVisible();
};

const alterar = async (page: Page, estado: string, justificacao: string) => {
  await page.getByLabel(estado).check();
  await page.getByLabel('Justificação').fill(justificacao);
  await page.getByRole('button', { name: 'Alterar estado' }).click();
};

test('UC09 envia para manutenção e termina a manutenção, com o histórico', async ({ page }) => {
  await abrir(page);
  await procurar(page, '1');
  await expect(page.getByTestId('ficha-exemplar')).toContainText('Os Maias');
  await expect(page.getByTestId('estado-exemplar')).toHaveText('Disponível');
  await expect(page.getByText('Ainda não houve alterações de estado.')).toBeVisible();

  await expect(page.getByRole('button', { name: 'Alterar estado' })).toBeDisabled();
  await alterar(page, 'Em manutenção', 'Lombada descolada');
  await expect(page.getByRole('alert')).toHaveText('O exemplar passou a: Em manutenção.');
  await expect(page.getByTestId('estado-exemplar')).toHaveText('Em manutenção');

  await alterar(page, 'Disponível (fim da manutenção, exemplar reparado)', 'Colada');
  await expect(page.getByTestId('estado-exemplar')).toHaveText('Disponível');
  const historico = page.getByTestId('alteracao');
  await expect(historico).toHaveCount(2);
  await expect(historico.nth(0)).toContainText('Em manutenção → Disponível');
  await expect(historico.nth(0)).toContainText('Bento Bibliotecário');
  await expect(historico.nth(1)).toContainText('Lombada descolada');
});

test('UC09 5a o exemplar reparado fica bom e vai para a reserva da fila', async ({ page }) => {
  await entrar(page, 'bibliotecario');
  // O exemplar 3 é devolvido danificado: vai para manutenção sem passar pela fila (UC02 4a).
  await page.getByRole('link', { name: 'Devoluções' }).click();
  await page.getByLabel('Identificador do exemplar').fill('3');
  await page.getByLabel('O exemplar está danificado').check();
  await page.getByRole('button', { name: 'Devolver' }).click();
  await expect(page.getByRole('alert').last()).toHaveText('O exemplar foi enviado para manutenção.');

  await page.getByRole('link', { name: 'Exemplares' }).click();
  // A página das devoluções tem um campo com o mesmo nome: espera pela página nova antes de escrever.
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Estado dos exemplares');
  await procurar(page, '3');
  await expect(page.getByTestId('ficha-exemplar')).toContainText('Danificado');
  await alterar(page, 'Disponível (fim da manutenção, exemplar reparado)', 'Reparado');

  await expect(page.getByRole('alert')).toHaveText(
    'O exemplar foi reparado e ficou para uma reserva. Coloque-o no local das reservas.',
  );
  await expect(page.getByTestId('estado-exemplar')).toHaveText('Reservado');
  await expect(page.getByTestId('ficha-exemplar')).toContainText('Bom estado');
});

test('UC09 um exemplar perdido não muda mais de estado', async ({ page }) => {
  await abrir(page);
  await procurar(page, '2');
  await alterar(page, 'Perdido', 'Não encontrado no inventário');

  await expect(page.getByTestId('estado-exemplar')).toHaveText('Perdido');
  await expect(page.getByText('O exemplar foi dado como perdido. Este estado é final.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Alterar estado' })).toHaveCount(0);
});

test('UC09 4a um exemplar emprestado não muda de estado', async ({ page }) => {
  await abrir(page);
  await procurar(page, '5');

  await expect(page.getByTestId('estado-exemplar')).toHaveText('Emprestado');
  await expect(page.getByText('O exemplar está emprestado. Registe primeiro a devolução')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Alterar estado' })).toHaveCount(0);
});

test('UC09 4b um exemplar reservado não muda de estado aqui', async ({ page }) => {
  await abrir(page);
  await procurar(page, '4');

  await expect(page.getByText('O exemplar está reservado à espera de levantamento')).toBeVisible();
});

test('UC09 exemplar inexistente', async ({ page }) => {
  await abrir(page);
  await page.getByLabel('Identificador do exemplar').fill('999');
  await page.getByLabel('Identificador do exemplar').press('Enter');

  await expect(page.getByRole('alert')).toHaveText('Não existe nenhum exemplar com esse identificador.');
});

test('só o bibliotecário gere os exemplares', async ({ page }) => {
  await entrar(page, 'gestor');
  await page.goto('/backoffice/exemplares');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sem acesso a esta página');
});
