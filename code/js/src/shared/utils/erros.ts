/** Mensagem a mostrar para um código de erro da API, ou uma genérica se o código não estiver traduzido. */
export const mensagemErro = (t: (chave: string) => string, codigo: string) => {
  const chave = `erro.${codigo}`;
  const texto = t(chave);
  return texto === chave ? t('erro.desconhecido') : texto;
};

/** Os identificadores de exemplar são números inteiros positivos. */
export const lerIdentificador = (texto: string): number | null =>
  /^\d{1,15}$/.test(texto.trim()) ? Number(texto.trim()) : null;
