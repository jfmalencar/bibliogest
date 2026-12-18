import type { EstadoOperacional } from '@/shared/services/emprestimos/emprestimos.types';

import type { DTOObra } from './catalogo.types';

// As mesmas obras e exemplares de R__exemplos.sql, no backend.

const livro = (
  idObra: number,
  codigo: string,
  nomeObra: string,
  autor: string,
  editora: string,
  anoPublicacao: number,
  categoria: string,
  exemplares: [number, string, EstadoOperacional][],
  edicao: string | null = null,
): DTOObra => ({
  idObra, tipo: 'LIVRO', codigo, nomeObra, autor, editora, anoPublicacao, categoria,
  capa: null, edicao, volume: null, numero: null,
  exemplares: exemplares.map(([idExemplar, localizacaoEstante, estadoOperacional]) =>
    ({ idExemplar, localizacaoEstante, estadoOperacional })),
});

const revista = (idObra: number, numero: number, idExemplar: number): DTOObra => ({
  idObra, tipo: 'REVISTA', codigo: '21821356', nomeObra: 'Ciência & Futuro', autor: 'Vários',
  editora: 'Ciência Viva', anoPublicacao: 2026, categoria: 'Ciência', capa: null, edicao: null,
  volume: 3, numero, exemplares: [{ idExemplar, localizacaoEstante: 'R-01', estadoOperacional: 'DISPONIVEL' }],
});

export const obrasIniciais = (): DTOObra[] => [
  livro(1, '9789720049575', 'Os Maias', 'Eça de Queirós', 'Porto Editora', 2016, 'Romance',
    [[1, 'A-01', 'DISPONIVEL'], [2, 'A-01', 'DISPONIVEL']], '1.ª'),
  livro(2, '9789722124768', 'Memorial do Convento', 'José Saramago', 'Porto Editora', 2020, 'Romance',
    [[3, 'A-02', 'EMPRESTADO']]),
  livro(3, '9789720049582', 'A Cidade e as Serras', 'Eça de Queirós', 'Porto Editora', 2017, 'Romance',
    [[4, 'A-03', 'RESERVADO']]),
  livro(4, '9789723716405', 'Livro do Desassossego', 'Fernando Pessoa', 'Assírio & Alvim', 2014, 'Prosa',
    [[5, 'B-01', 'EMPRESTADO'], [6, 'B-01', 'EMPRESTADO'], [7, 'B-01', 'EMPRESTADO'], [8, 'B-01', 'EMPRESTADO'],
      [9, 'B-01', 'EMPRESTADO'], [10, 'B-01', 'DISPONIVEL']]),
  livro(5, '9789722361453', 'Mensagem', 'Fernando Pessoa', 'Assírio & Alvim', 2019, 'Poesia',
    [[11, 'C-01', 'DISPONIVEL'], [12, 'C-01', 'DISPONIVEL']]),
  livro(6, '9789896601232', 'Ensaio sobre a Cegueira', 'José Saramago', 'Porto Editora', 2021, 'Romance',
    [[13, 'A-04', 'EM_MANUTENCAO']]),
  livro(7, '9789895620715', 'Introdução à Programação em Kotlin', 'Ana Ribeiro', 'FCA', 2025, 'Informática',
    [[14, 'D-01', 'DISPONIVEL']], '2.ª'),
  revista(8, 1, 15),
  revista(9, 2, 16),
];
