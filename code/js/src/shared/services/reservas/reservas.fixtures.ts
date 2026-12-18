import type { EstadoReserva } from './reservas.types';

// As mesmas reservas de R__exemplos.sql, no backend. As obras e os exemplares vêm de catalogo.fixtures.ts.

export type ReservaSimulada = {
  idReserva: number;
  idObra: number;
  idRequisitante: number;
  estado: EstadoReserva;
  diasDesdeReserva: number;
  idExemplar: number | null;
  diasAteLimite: number | null;
};

/** Contas suspensas, que não reservam e que a fila de espera ignora (Simão). */
export const requisitantesSuspensos = [2];

export const reservasIniciais = (): ReservaSimulada[] => [
  // A Lia espera pelo Memorial do Convento, emprestado à Rita.
  { idReserva: 1, idObra: 2, idRequisitante: 5, estado: 'PENDENTE', diasDesdeReserva: 3, idExemplar: null, diasAteLimite: null },
  // O exemplar 4 de A Cidade e as Serras está à espera de que a Rita o levante.
  { idReserva: 2, idObra: 3, idRequisitante: 1, estado: 'AGUARDANDO_LEVANTAMENTO', diasDesdeReserva: 5, idExemplar: 4, diasAteLimite: 2 },
];
