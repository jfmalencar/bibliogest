import { readFile } from 'node:fs/promises';

import { expect, test, type Page } from '@playwright/test';

import { entrar } from './entrar';

// Resultados de relatorios.fixtures.ts. O simulador não tem dados antes de 2020 (cenário 4a).

const abrir = async (page: Page) => {
  await entrar(page, 'gestor');
  await page.getByRole('link', { name: 'Relatórios' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Relatórios de utilização');
};

const linhas = (page: Page) => page.getByTestId('tabela-relatorio').locator('tbody tr');

const outrasDatas = async (page: Page, inicio: string, fim: string) => {
  await page.getByLabel('Período').selectOption('personalizado');
  await page.getByLabel('De', { exact: true }).fill(inicio);
  await page.getByLabel('Até', { exact: true }).fill(fim);
  await page.getByRole('button', { name: 'Aplicar' }).click();
};

test('UC10 a taxa de rotação do ano letivo, com indicadores, gráfico e tabela', async ({ page }) => {
  await abrir(page);

  await expect(page.getByRole('radio', { name: 'Taxa de rotação do acervo' })).toHaveAttribute('aria-checked', 'true');
  await expect(page.getByTestId('periodo')).toContainText(/De 1 de setembro de \d{4} a/);
  await expect(page.getByTestId('indicador-emprestimos')).toContainText('10');
  await expect(page.getByTestId('indicador-taxa')).toContainText('0,63');
  await expect(page.getByTestId('grafico')).toHaveAttribute('aria-label', /Taxa de rotação por Categoria/);
  await expect(page.getByTestId('grafico').locator('.grafico-linha')).toHaveCount(5);
  await expect(linhas(page)).toHaveCount(5);
  await expect(linhas(page).first()).toContainText('Prosa');
  await expect(linhas(page).first()).toContainText('0,83');
});

test('UC10 as obras mais requisitadas e o histórico de atrasos', async ({ page }) => {
  await abrir(page);
  await page.getByRole('radio', { name: 'Obras mais requisitadas' }).click();
  await expect(page.getByRole('heading', { level: 2 })).toHaveText('Obras mais requisitadas');
  await expect(linhas(page).first()).toContainText('Livro do Desassossego');

  await page.getByRole('radio', { name: 'Histórico de atrasos' }).click();
  await expect(page.getByText('Os leitores não são identificados.')).toBeVisible();
  await expect(page.getByTestId('indicador-percentagem_atrasos')).toContainText(/66,7\s?%/);
  await expect(page.getByTestId('indicador-dias_medios')).toContainText('4,5 dias');
  await expect(linhas(page).first()).toContainText('outubro de 2026');
});

test('UC10 reservas não satisfeitas sem reservas terminadas mostra um travessão', async ({ page }) => {
  await abrir(page);
  await page.getByRole('radio', { name: 'Reservas não satisfeitas por categoria' }).click();

  await expect(page.getByTestId('indicador-satisfacao')).toContainText('—');
});

test('UC10 4a período sem dados', async ({ page }) => {
  await abrir(page);
  await outrasDatas(page, '2010-01-01', '2010-12-31');

  await expect(page.getByRole('alert')).toContainText('Não há dados neste período');
  await expect(page.getByTestId('tabela-relatorio')).toHaveCount(0);
});

test('UC10 período invertido', async ({ page }) => {
  await abrir(page);
  await outrasDatas(page, '2026-12-01', '2026-01-01');

  await expect(page.getByRole('alert')).toHaveText('O período tem de começar antes de acabar e não pode passar de 10 anos.');
});

test('UC10 exporta em CSV', async ({ page }) => {
  await abrir(page);
  const transferencia = page.waitForEvent('download');
  await page.getByRole('button', { name: 'Exportar CSV' }).click();
  const ficheiro = await transferencia;

  expect(ficheiro.suggestedFilename()).toMatch(/^bibliogest-rotacao-\d{4}-09-01-a-\d{4}-\d{2}-\d{2}\.csv$/);
  const conteudo = await readFile((await ficheiro.path())!, 'utf-8');
  expect(conteudo).toContain('Prosa;6;5;0,8333');
});

test('UC10 Exportar PDF abre a impressão de uma versão só com o relatório', async ({ page }) => {
  await abrir(page);
  await page.evaluate(() => {
    (window as unknown as { impresso: boolean }).impresso = false;
    window.print = () => { (window as unknown as { impresso: boolean }).impresso = true; };
  });
  await page.getByRole('button', { name: 'Exportar PDF' }).click();
  expect(await page.evaluate(() => (window as unknown as { impresso: boolean }).impresso)).toBe(true);

  await page.emulateMedia({ media: 'print' });
  await expect(page.getByRole('radiogroup')).toBeHidden();
  await expect(page.getByRole('button', { name: 'Exportar CSV' })).toBeHidden();
  await expect(page.getByTestId('tabela-relatorio')).toBeVisible();
});

test('só o gestor consulta os relatórios', async ({ page }) => {
  await entrar(page, 'bibliotecario');
  await expect(page.getByRole('link', { name: 'Relatórios' })).toHaveCount(0);
  await page.goto('/backoffice/relatorios');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sem acesso a esta página');
});

test('RS02 os relatórios em inglês', async ({ page }) => {
  await abrir(page);
  await page.getByTestId('seletor-idioma').selectOption('en');

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Usage reports');
  await expect(page.getByTestId('indicador-taxa')).toContainText('0.63');
});
