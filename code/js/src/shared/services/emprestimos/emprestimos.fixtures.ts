import type { EstadoOperacional } from './emprestimos.types';

// Os mesmos dados de R__contas.sql e R__exemplos.sql, no backend.

export const limiteEmprestimos = 5;
export const prazoEmprestimoDias = 15;

export type RequisitanteSimulado = { id: number; nome: string; numeroLeitor: string; suspensa: boolean };
export type ExemplarSimulado = { id: number; obra: string; estado: EstadoOperacional; danificado?: boolean };
/** [diasDesdeDevolucao]: só nos empréstimos concluídos (UC08, histórico). */
export type EmprestimoSimulado = {
  id: number;
  idExemplar: number;
  idRequisitante: number;
  diasAteLimite: number;
  diasDesdeDevolucao?: number;
};
export type ReservaSimulada = {
  id: number;
  obra: string;
  idRequisitante: number;
  idExemplar: number | null;
  diasDesdeReserva: number;
};

export const requisitantesIniciais = (): RequisitanteSimulado[] => [
  { id: 1, nome: 'Rita Requisitante', numeroLeitor: 'L000001', suspensa: false },
  { id: 2, nome: 'Simão Suspenso', numeroLeitor: 'L000002', suspensa: true },
  { id: 5, nome: 'Lia Limite', numeroLeitor: 'L000003', suspensa: false },
];

export const exemplaresIniciais = (): ExemplarSimulado[] => [
  { id: 1, obra: 'Os Maias', estado: 'DISPONIVEL' },
  { id: 2, obra: 'Os Maias', estado: 'DISPONIVEL' },
  { id: 3, obra: 'Memorial do Convento', estado: 'EMPRESTADO' },
  { id: 4, obra: 'A Cidade e as Serras', estado: 'RESERVADO' },
  ...[5, 6, 7, 8, 9].map((id): ExemplarSimulado => ({ id, obra: 'Livro do Desassossego', estado: 'EMPRESTADO' })),
  { id: 10, obra: 'Livro do Desassossego', estado: 'DISPONIVEL' },
  { id: 11, obra: 'Mensagem', estado: 'DISPONIVEL' },
  { id: 12, obra: 'Mensagem', estado: 'DISPONIVEL' },
  { id: 13, obra: 'Ensaio sobre a Cegueira', estado: 'EM_MANUTENCAO', danificado: true },
  { id: 14, obra: 'Introdução à Programação em Kotlin', estado: 'DISPONIVEL' },
  { id: 15, obra: 'Ciência & Futuro', estado: 'DISPONIVEL' },
  { id: 16, obra: 'Ciência & Futuro', estado: 'DISPONIVEL' },
];

/** UC08: o histórico da Rita, um devolvido a tempo e outro com atraso. A Lia não tem histórico. */
export const historicoInicial = (): EmprestimoSimulado[] => [
  { id: 7, idExemplar: 1, idRequisitante: 1, diasAteLimite: -55, diasDesdeDevolucao: 58 },
  { id: 8, idExemplar: 11, idRequisitante: 1, diasAteLimite: -25, diasDesdeDevolucao: 21 },
];

export const emprestimosIniciais = (): EmprestimoSimulado[] => [
  { id: 1, idExemplar: 3, idRequisitante: 1, diasAteLimite: -5 },
  ...[5, 6, 7, 8, 9].map((idExemplar, i) => ({ id: i + 2, idExemplar, idRequisitante: 5, diasAteLimite: 13 })),
];

export const reservasIniciais = (): ReservaSimulada[] => [
  { id: 1, obra: 'Memorial do Convento', idRequisitante: 5, idExemplar: null, diasDesdeReserva: 3 },
  { id: 2, obra: 'A Cidade e as Serras', idRequisitante: 1, idExemplar: 4, diasDesdeReserva: 5 },
];
