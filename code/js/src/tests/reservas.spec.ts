import { expect, test, type Page } from '@playwright/test';

import { entrar, preencherEntrada } from './entrar';

// Dados de reservas.fixtures.ts e catalogo.fixtures.ts, iguais aos de R__exemplos.sql: a Rita (requisitante)
// tem A Cidade e as Serras à espera de levantamento e a Lia (limite) está na fila do Memorial do Convento.

const ficha = async (page: Page, idObra: number, titulo: string) => {
  await page.goto(`/catalogo/${idObra}`);
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(titulo);
};

const reservas = (page: Page) => page.getByTestId('reserva');

test('UC03 reserva uma obra sem exemplares livres e fica no fim da fila', async ({ page }) => {
  await entrar(page, 'requisitante');
  await ficha(page, 2, 'Memorial do Convento');
  await expect(page.getByText('Ao reservar, fica na fila de espera.')).toBeVisible();
  await page.getByRole('button', { name: 'Reservar' }).click();

  await expect(page.getByRole('alert')).toContainText('Reserva registada');
  await expect(page.getByRole('alert')).toContainText('Está na posição 2 da fila de espera.');

  await page.getByRole('link', { name: 'Ver as minhas reservas' }).click();
  await expect(reservas(page)).toHaveCount(2);
  await expect(reservas(page).nth(1)).toContainText('Memorial do Convento');
  await expect(reservas(page).nth(1)).toContainText('Na fila de espera, posição 2');
});

test('UC03 2a uma obra com exemplares livres não tem a opção de reservar', async ({ page }) => {
  await entrar(page, 'requisitante');
  await ficha(page, 1, 'Os Maias');

  await expect(page.getByText('Há exemplares livres: pode pedir um empréstimo no balcão da biblioteca.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Reservar' })).toHaveCount(0);
});

test('UC03 3a uma obra já reservada não volta a ser reservada', async ({ page }) => {
  await entrar(page, 'requisitante');
  await ficha(page, 3, 'A Cidade e as Serras');

  await expect(page.getByText('Já tem uma reserva ativa desta obra.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Reservar' })).toHaveCount(0);
});

test('UC03 3a uma conta suspensa não reserva', async ({ page }) => {
  await entrar(page, 'suspenso');
  await ficha(page, 2, 'Memorial do Convento');
  await page.getByRole('button', { name: 'Reservar' }).click();

  await expect(page.getByRole('alert')).toHaveText(
    'A sua conta está suspensa, por isso não pode fazer reservas. Fale com a biblioteca.',
  );
});

test('UC03 sem sessão, iniciar sessão volta à ficha para reservar', async ({ page }) => {
  await ficha(page, 6, 'Ensaio sobre a Cegueira');
  await page.getByRole('link', { name: 'Inicie sessão para reservar.' }).click();
  await preencherEntrada(page, 'requisitante');

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Ensaio sobre a Cegueira');
  await page.getByRole('button', { name: 'Reservar' }).click();
  await expect(page.getByRole('alert')).toContainText('Está na posição 1 da fila de espera.');
});

test('UC07 cancelar pede confirmação, e manter a reserva não muda nada (4a)', async ({ page }) => {
  await entrar(page, 'requisitante');
  await page.getByRole('link', { name: 'As minhas reservas' }).click();
  await expect(reservas(page)).toHaveCount(1);
  await expect(reservas(page)).toContainText('Exemplar à sua espera: levante-o até');

  await page.getByRole('button', { name: 'Cancelar reserva' }).click();
  await expect(page.getByRole('alertdialog')).toContainText('Quer cancelar a reserva de A Cidade e as Serras?');
  await expect(page.getByRole('alertdialog')).toContainText('passa para a pessoa seguinte');
  await expect(page.getByRole('button', { name: 'Manter a reserva' })).toBeFocused();
  await page.keyboard.press('Enter');

  await expect(page.getByRole('alertdialog')).toHaveCount(0);
  await expect(reservas(page)).toHaveCount(1);
});

test('UC07 cancela a reserva depois de confirmar', async ({ page }) => {
  await entrar(page, 'requisitante');
  await page.getByRole('link', { name: 'As minhas reservas' }).click();
  await page.getByRole('button', { name: 'Cancelar reserva' }).click();
  await page.getByRole('button', { name: 'Sim, cancelar' }).click();

  await expect(page.getByRole('alert')).toContainText('Reserva cancelada');
  await expect(page.getByRole('alert')).toContainText('A Cidade e as Serras');
  await expect(page.getByText('Não tem reservas ativas.')).toBeVisible();
});

test('UC07 Esc fecha a confirmação', async ({ page }) => {
  await entrar(page, 'limite');
  await page.getByRole('link', { name: 'As minhas reservas' }).click();
  await expect(reservas(page)).toContainText('Na fila de espera, posição 1');
  await page.getByRole('button', { name: 'Cancelar reserva' }).click();
  await page.keyboard.press('Escape');

  await expect(page.getByRole('alertdialog')).toHaveCount(0);
});

test('só o requisitante vê as reservas e a opção de reservar', async ({ page }) => {
  await entrar(page, 'bibliotecario');
  await page.goto('/');
  await expect(page.getByRole('link', { name: 'As minhas reservas' })).toHaveCount(0);
  await ficha(page, 2, 'Memorial do Convento');
  await expect(page.getByRole('button', { name: 'Reservar' })).toHaveCount(0);

  await page.goto('/reservas');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sem acesso a esta página');
});

test('RS02 as reservas em inglês', async ({ page }) => {
  await entrar(page, 'requisitante');
  await page.getByTestId('seletor-idioma').selectOption('en');
  await page.getByRole('link', { name: 'My reservations' }).click();

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('My reservations');
  await expect(reservas(page)).toContainText('A copy is waiting for you: collect it by');
});
