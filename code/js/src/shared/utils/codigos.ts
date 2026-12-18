import type { TipoObra } from '@/shared/services/catalogo/catalogo.types';

// As mesmas regras de CodigoObra.kt, no backend: aceita hífenes e espaços e devolve o código sem eles.

const limpar = (texto: string) => texto.replace(/[\s-]/g, '').toUpperCase();
const digito = (c: string) => (c === 'X' ? 10 : Number(c));
const soma = (c: string, peso: (i: number) => number) => [...c].reduce((s, ch, i) => s + peso(i) * digito(ch), 0);

const isbn10 = (c: string) => /^\d{9}[\dX]$/.test(c) && soma(c, (i) => 10 - i) % 11 === 0;
const isbn13 = (c: string) => /^97[89]\d{10}$/.test(c) && soma(c, (i) => (i % 2 === 0 ? 1 : 3)) % 10 === 0;
const issn = (c: string) => /^\d{7}[\dX]$/.test(c) && soma(c, (i) => 8 - i) % 11 === 0;

/** O código normalizado, ou null se não for válido. */
export const normalizarCodigo = (tipo: TipoObra, texto: string): string | null => {
  const c = limpar(texto);
  const valido = tipo === 'LIVRO' ? isbn10(c) || isbn13(c) : issn(c);
  return valido ? c : null;
};

/** O texto, se tiver a forma de um ISBN ou de um ISSN (pesquisa do UC05). */
export const candidatoCodigo = (texto: string): string | null => {
  const c = limpar(texto);
  return /^\d{7,12}[\dX]$/.test(c) ? c : null;
};

/** ISSN com o hífen do meio, como vem impresso; o ISBN fica como está, porque os hífenes variam por país. */
export const formatarCodigo = (tipo: TipoObra, codigo: string) =>
  tipo === 'REVISTA' && codigo.length === 8 ? `${codigo.slice(0, 4)}-${codigo.slice(4)}` : codigo;

/** Para comparar texto sem acentos nem maiúsculas, como a função normalizar_pesquisa da base de dados. */
export const normalizarTexto = (texto: string) => texto.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
