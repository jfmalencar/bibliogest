import { expect, test, type Page } from '@playwright/test';

import { entrar } from './entrar';

// Dados de emprestimos.fixtures.ts, iguais aos de R__exemplos.sql: a Rita (requisitante) tem o Memorial do
// Convento em atraso e dois empréstimos concluídos; a Lia (limite) tem 5 ativos e nenhum histórico.

const abrir = async (page: Page, conta: string) => {
  await entrar(page, conta);
  await page.getByRole('link', { name: 'Os meus empréstimos' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Os meus empréstimos');
};

test('UC08 mostra os empréstimos ativos com a data limite e o atraso', async ({ page }) => {
  await abrir(page, 'requisitante');

  const ativo = page.getByTestId('emprestimo-ativo');
  await expect(ativo).toHaveCount(1);
  await expect(ativo).toContainText('Memorial do Convento');
  await expect(ativo).toContainText('Emprestado em');
  await expect(ativo).toContainText(/Em atraso desde .* \(5 dias\)\. Devolva-o no balcão\./);
});

test('UC08 o histórico vem do mais recente para o mais antigo', async ({ page }) => {
  await abrir(page, 'requisitante');
  await expect(page.getByTestId('emprestimo-concluido')).toHaveCount(0);
  await page.getByRole('button', { name: 'Ver o histórico' }).click();

  const concluidos = page.getByTestId('emprestimo-concluido');
  await expect(concluidos).toHaveCount(2);
  await expect(concluidos.nth(0)).toContainText('Mensagem');
  await expect(concluidos.nth(0)).toContainText('devolvido com atraso');
  await expect(concluidos.nth(1)).toContainText('Os Maias');
  await expect(concluidos.nth(1)).not.toContainText('devolvido com atraso');
});

test('UC08 2a sem empréstimos ativos e 4a sem histórico', async ({ page }) => {
  await abrir(page, 'suspenso');
  await expect(page.getByTestId('sem-ativos')).toHaveText('Não tem empréstimos ativos.');

  await page.getByRole('button', { name: 'Ver o histórico' }).click();
  await expect(page.getByTestId('sem-historico')).toHaveText('Ainda não tem empréstimos concluídos.');
});

test('UC08 cada leitor vê só os seus empréstimos', async ({ page }) => {
  await abrir(page, 'limite');

  await expect(page.getByTestId('emprestimo-ativo')).toHaveCount(5);
  await expect(page.getByTestId('emprestimo-ativo').first()).toContainText('Livro do Desassossego');
  await expect(page.getByText('Memorial do Convento')).toHaveCount(0);
});

test('só o requisitante tem a área pessoal', async ({ page }) => {
  await entrar(page, 'bibliotecario');
  await page.goto('/emprestimos');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sem acesso a esta página');
});

test('RS02 a área pessoal em inglês', async ({ page }) => {
  await abrir(page, 'requisitante');
  await page.getByTestId('seletor-idioma').selectOption('en');

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('My loans');
  await expect(page.getByTestId('emprestimo-ativo')).toContainText('Overdue since');
});
