import { expect, test, type Page } from '@playwright/test';

import { entrar } from './entrar';

// Códigos de contas.fixtures.ts: K7QM-3XRP válido, USAD-7Q2W já utilizado, EXPR-4D9Z expirado.

const preencher = async (page: Page, valores: Partial<Record<string, string>>) => {
  const todos = {
    Nome: 'Maria Leitora',
    'Nome de utilizador': 'maria',
    Email: 'maria@exemplo.pt',
    'Palavra-passe': 'segredo123',
    'Repita a palavra-passe': 'segredo123',
    'Código de autorização': 'k7qm 3xrp',
    ...valores,
  };
  for (const [rotulo, valor] of Object.entries(todos)) {
    await page.getByLabel(rotulo, { exact: true }).fill(valor ?? '');
  }
};

const criar = (page: Page) => page.getByRole('button', { name: 'Criar conta' }).click();

const abrir = async (page: Page) => {
  await page.goto('/entrar');
  await page.getByRole('link', { name: 'Criar conta com o código da biblioteca' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Criar conta');
};

test('UC11 cria a conta com o código e o leitor inicia sessão', async ({ page }) => {
  await abrir(page);
  await preencher(page, {});
  await criar(page);

  await expect(page.getByRole('alert')).toContainText('Bem-vindo, Maria Leitora');
  await expect(page.getByTestId('numero-leitor')).toHaveText('L000004');

  await page.getByRole('main').getByRole('link', { name: 'Entrar' }).click();
  await expect(page.getByLabel('Nome de utilizador')).toHaveValue('maria');
  await expect(page.getByLabel('Palavra-passe')).toBeFocused();
  await page.keyboard.type('segredo123');
  await page.keyboard.press('Enter');
  await expect(page.getByTestId('menu-sessao')).toContainText('Maria Leitora');
});

test('UC11 4b assinala os campos a corrigir e mantém os dados', async ({ page }) => {
  await abrir(page);
  await preencher(page, { Email: 'sem-arroba', 'Repita a palavra-passe': 'outra-coisa' });
  await criar(page);

  await expect(page.getByLabel('Email', { exact: true })).toHaveAttribute('aria-invalid', 'true');
  await expect(page.getByLabel('Email', { exact: true })).toBeFocused();
  await expect(page.getByText('Escreva um email válido, por exemplo nome@exemplo.pt.')).toBeVisible();
  await expect(page.getByText('As duas palavras-passe não coincidem.')).toBeVisible();
  await expect(page.getByLabel('Nome', { exact: true })).toHaveValue('Maria Leitora');
  await expect(page.getByLabel('Nome de utilizador')).not.toHaveAttribute('aria-invalid');
});

test('UC11 4a indica o nome de utilizador já em uso', async ({ page }) => {
  await abrir(page);
  await preencher(page, { 'Nome de utilizador': 'Requisitante' });
  await criar(page);

  await expect(page.getByText('Este nome de utilizador já está em uso. Escolha outro.')).toBeVisible();
  await expect(page.getByLabel('Nome de utilizador')).toBeFocused();
  await expect(page.getByLabel('Código de autorização')).toHaveValue('k7qm 3xrp');

  // O código não foi gasto: com outro nome, a conta é criada.
  await page.getByLabel('Nome de utilizador').fill('maria');
  await criar(page);
  await expect(page.getByTestId('numero-leitor')).toHaveText('L000004');
});

for (const [cenario, codigo] of [['já utilizado', 'USAD-7Q2W'], ['expirado', 'EXPR-4D9Z'], ['inexistente', 'ZZZZ-ZZZZ']]) {
  test(`UC11 4c código ${cenario}`, async ({ page }) => {
    await abrir(page);
    await preencher(page, { 'Código de autorização': codigo });
    await criar(page);

    await expect(page.getByText('Este código não é válido: não existe, já foi usado ou passou a validade.')).toBeVisible();
    await expect(page.getByLabel('Código de autorização')).toBeFocused();
  });
}

test('UC13 o bibliotecário emite um código que cria uma só conta', async ({ page }) => {
  await entrar(page, 'bibliotecario');
  await page.getByRole('link', { name: 'Códigos de leitor' }).click();
  await page.getByRole('button', { name: 'Emitir código' }).click();

  const codigo = (await page.getByTestId('codigo').textContent()) ?? '';
  expect(codigo).toMatch(/^[A-HJKMNP-Z2-9]{4}-[A-HJKMNP-Z2-9]{4}$/);
  await expect(page.getByTestId('validade')).toContainText('Válido até');
  await expect(page.getByRole('heading', { name: 'Código emitido' })).toBeFocused();

  // A mesma página continua carregada: o simulador guarda o código. Sai e cria a conta com ele.
  await page.getByRole('button', { name: 'Sair' }).click();
  await page.getByRole('link', { name: 'Entrar' }).first().click();
  await page.getByRole('link', { name: 'Criar conta com o código da biblioteca' }).click();
  await preencher(page, { 'Nome de utilizador': 'joao', Email: 'joao@exemplo.pt', 'Código de autorização': codigo });
  await criar(page);
  await expect(page.getByTestId('numero-leitor')).toHaveText('L000004');

  await page.getByRole('main').getByRole('link', { name: 'Entrar' }).click();
  await page.getByRole('link', { name: 'Criar conta com o código da biblioteca' }).click();
  await preencher(page, { 'Nome de utilizador': 'ana', Email: 'ana@exemplo.pt', 'Código de autorização': codigo });
  await criar(page);
  await expect(page.getByText('Este código não é válido')).toBeVisible();
});

test('com sessão iniciada não se cria outra conta', async ({ page }) => {
  await entrar(page, 'requisitante');
  await page.goto('/registar');
  await expect(page.getByRole('heading', { level: 1 })).not.toHaveText('Criar conta');
});

test('só o bibliotecário emite códigos', async ({ page }) => {
  await entrar(page, 'gestor');
  await expect(page.getByRole('link', { name: 'Códigos de leitor' })).toHaveCount(0);
  await page.goto('/backoffice/codigos');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sem acesso a esta página');
});

test('RS02 o registo em inglês', async ({ page }) => {
  await page.goto('/registar');
  await page.getByTestId('seletor-idioma').selectOption('en');

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Create account');
  await expect(page.getByLabel('Authorisation code')).toBeVisible();
});
