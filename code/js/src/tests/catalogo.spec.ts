import { expect, test, type Page } from '@playwright/test';

// Dados de catalogo.fixtures.ts, iguais aos de R__exemplos.sql: 9 obras, das quais 2 números de uma revista.

const pesquisar = async (page: Page, texto: string) => {
  await page.getByLabel('Pesquisar no catálogo').fill(texto);
  await page.getByLabel('Pesquisar no catálogo').press('Enter');
};

const titulos = (page: Page) => page.getByTestId('resultado').getByRole('link');

test('UC05 a página inicial mostra o catálogo, sem iniciar sessão', async ({ page }) => {
  await page.goto('/');

  await expect(page.getByTestId('total-resultados')).toHaveText('9 obras encontradas');
  await expect(titulos(page).first()).toHaveText('A Cidade e as Serras');
  await expect(page.getByTestId('capa-omissao').first()).toBeVisible();
});

test('UC05 pesquisa por palavras sem acentos, em qualquer ordem', async ({ page }) => {
  await page.goto('/');
  await pesquisar(page, 'queiros eca');

  await expect(titulos(page)).toHaveText(['A Cidade e as Serras', 'Os Maias']);
  await expect(page).toHaveURL(/q=queiros\+eca/);
});

test('UC05 pesquisa pelo ISBN com hífenes', async ({ page }) => {
  await page.goto('/');
  await pesquisar(page, '978-972-0-04957-5');

  await expect(titulos(page)).toHaveText(['Os Maias']);
  await expect(page.getByTestId('total-resultados')).toHaveText('1 obra encontrada');
});

test('UC05 indica se há exemplares livres e filtra por categoria e disponibilidade', async ({ page }) => {
  await page.goto('/');
  await pesquisar(page, 'Memorial');
  await expect(page.getByTestId('resultado')).toHaveCount(1);
  await expect(page.getByTestId('resultado')).toContainText('Sem exemplares livres de momento');

  await pesquisar(page, '');
  await page.getByLabel('Categoria').selectOption('Romance');
  await expect(titulos(page)).toHaveText(['A Cidade e as Serras', 'Ensaio sobre a Cegueira', 'Memorial do Convento', 'Os Maias']);

  await page.getByLabel('Só obras com exemplares livres').check();
  await expect(titulos(page)).toHaveText(['Os Maias']);
  await expect(page.getByTestId('resultado')).toContainText('Há exemplares livres');
});

test('UC05 3a pesquisa sem resultados sugere mudar os critérios', async ({ page }) => {
  await page.goto('/');
  await pesquisar(page, 'Camões Lusíadas');

  await expect(page.getByRole('alert')).toContainText('Não foram encontradas obras');
  await expect(page.getByRole('alert')).toContainText('Experimente usar menos palavras');
  await expect(page.getByTestId('resultado')).toHaveCount(0);
});

test('UC05 a ficha mostra os dados da obra sem identificar os exemplares e volta à mesma pesquisa', async ({ page }) => {
  await page.goto('/');
  await pesquisar(page, 'maias');
  await titulos(page).first().click();

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Os Maias');
  for (const texto of ['Eça de Queirós', 'Porto Editora', '2016', 'Romance', '9789720049575', '1.ª edição', 'Há exemplares livres']) {
    await expect(page.locator('article')).toContainText(texto);
  }
  await expect(page.locator('article')).not.toContainText('A-01');

  await page.getByRole('link', { name: 'Voltar à pesquisa' }).click();
  await expect(page.getByLabel('Pesquisar no catálogo')).toHaveValue('maias');
  await expect(titulos(page)).toHaveText(['Os Maias']);
});

test('UC05 os números de uma revista aparecem com o volume e o ISSN', async ({ page }) => {
  await page.goto('/');
  await pesquisar(page, 'ciencia futuro');

  await expect(page.getByTestId('resultado')).toHaveCount(2);
  await expect(page.getByTestId('resultado').nth(1)).toContainText('Vol. 3, n.º 2');
  await titulos(page).nth(1).click();
  await expect(page.locator('article')).toContainText('Revista');
  await expect(page.locator('article')).toContainText('2182-1356');
});

test('uma obra inexistente mostra o erro', async ({ page }) => {
  await page.goto('/catalogo/999');
  await expect(page.getByRole('alert')).toHaveText('A obra não existe no catálogo.');
});

test('RS02 o catálogo em inglês', async ({ page }) => {
  await page.goto('/');
  await page.getByTestId('seletor-idioma').selectOption('en');
  await page.getByLabel('Search the catalogue').fill('mensagem');
  await page.getByLabel('Search the catalogue').press('Enter');

  await expect(page.getByTestId('total-resultados')).toHaveText('1 work found');
  await expect(page.getByTestId('resultado')).toContainText('Copies available');
});
