import type { DTORelatorio, TipoRelatorio } from './relatorios.types';

// Resultados de exemplo para o simulador, coerentes com os dados de R__exemplos.sql. Servem para qualquer
// período depois de 2020; antes disso não há dados (UC10, cenário 4a).

type Conteudo = Omit<DTORelatorio, 'tipo' | 'inicio' | 'fim' | 'semDados'>;

const inteiros = (...colunas: string[]) => Object.fromEntries(colunas.map((c) => [c, 'INTEIRO' as const]));

export const relatoriosExemplo: Record<TipoRelatorio, Conteudo> = {
  rotacao: {
    indicadores: [
      { chave: 'emprestimos', valor: 10, formato: 'INTEIRO' },
      { chave: 'exemplares', valor: 16, formato: 'INTEIRO' },
      { chave: 'taxa', valor: 0.625, formato: 'DECIMAL' },
    ],
    colunas: ['categoria', 'exemplares', 'emprestimos', 'taxa'],
    formatos: { ...inteiros('exemplares', 'emprestimos'), taxa: 'DECIMAL' },
    linhas: [
      { categoria: 'Prosa', exemplares: 6, emprestimos: 5, taxa: 0.8333 },
      { categoria: 'Romance', exemplares: 5, emprestimos: 4, taxa: 0.8 },
      { categoria: 'Poesia', exemplares: 2, emprestimos: 1, taxa: 0.5 },
      { categoria: 'Ciência', exemplares: 2, emprestimos: 0, taxa: 0 },
      { categoria: 'Informática', exemplares: 1, emprestimos: 0, taxa: 0 },
    ],
    grafico: { rotulo: 'categoria', valor: 'taxa' },
  },
  'obras-mais-requisitadas': {
    indicadores: [{ chave: 'obras', valor: 4, formato: 'INTEIRO' }],
    colunas: ['posicao', 'obra', 'autor', 'categoria', 'emprestimos'],
    formatos: inteiros('posicao', 'emprestimos'),
    linhas: [
      { posicao: 1, obra: 'Livro do Desassossego', autor: 'Fernando Pessoa', categoria: 'Prosa', emprestimos: 5, idObra: 4 },
      { posicao: 2, obra: 'Os Maias', autor: 'Eça de Queirós', categoria: 'Romance', emprestimos: 2, idObra: 1 },
      { posicao: 3, obra: 'Memorial do Convento', autor: 'José Saramago', categoria: 'Romance', emprestimos: 2, idObra: 2 },
      { posicao: 4, obra: 'Mensagem', autor: 'Fernando Pessoa', categoria: 'Poesia', emprestimos: 1, idObra: 5 },
    ],
    grafico: { rotulo: 'obra', valor: 'emprestimos' },
  },
  'reservas-nao-satisfeitas': {
    indicadores: [
      { chave: 'reservas', valor: 2, formato: 'INTEIRO' },
      { chave: 'nao_satisfeitas', valor: 0, formato: 'INTEIRO' },
      { chave: 'satisfacao', valor: null, formato: 'PERCENTAGEM' },
    ],
    colunas: ['categoria', 'reservas', 'satisfeitas', 'expiradas', 'canceladas', 'em_espera', 'nao_satisfeitas'],
    formatos: inteiros('reservas', 'satisfeitas', 'expiradas', 'canceladas', 'em_espera', 'nao_satisfeitas'),
    linhas: [
      { categoria: 'Romance', reservas: 2, satisfeitas: 0, expiradas: 0, canceladas: 0, em_espera: 2, nao_satisfeitas: 0 },
    ],
    grafico: { rotulo: 'categoria', valor: 'nao_satisfeitas' },
  },
  atrasos: {
    indicadores: [
      { chave: 'com_prazo', valor: 3, formato: 'INTEIRO' },
      { chave: 'atrasados', valor: 2, formato: 'INTEIRO' },
      { chave: 'percentagem_atrasos', valor: 0.6667, formato: 'PERCENTAGEM' },
      { chave: 'dias_medios', valor: 4.5, formato: 'DIAS' },
    ],
    colunas: ['mes', 'com_prazo', 'atrasados', 'percentagem_atrasos', 'dias_medios'],
    formatos: { ...inteiros('com_prazo', 'atrasados'), percentagem_atrasos: 'PERCENTAGEM', dias_medios: 'DIAS' },
    linhas: [
      { mes: '2026-10', com_prazo: 1, atrasados: 0, percentagem_atrasos: 0, dias_medios: null },
      { mes: '2026-11', com_prazo: 1, atrasados: 1, percentagem_atrasos: 1, dias_medios: 4 },
      { mes: '2026-12', com_prazo: 1, atrasados: 1, percentagem_atrasos: 1, dias_medios: 5 },
    ],
    grafico: { rotulo: 'mes', valor: 'atrasados' },
  },
};

/** Antes desta data o simulador não tem dados. */
export const inicioDosDados = '2020-01-01';
