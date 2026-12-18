import type { ApiResult } from '@/shared/services/http/client';

export type EstadoOperacional = 'DISPONIVEL' | 'EMPRESTADO' | 'RESERVADO' | 'EM_MANUTENCAO' | 'PERDIDO';

export type DTORequisitante = {
  idRequisitante: number;
  nome: string;
  numeroLeitor: string;
  emprestimosAtivos: number;
  limiteEmprestimos: number;
};

export type DTOConfirmacaoEmprestimo = {
  idEmprestimo: number;
  idExemplar: number;
  nomeObra: string;
  nomeRequisitante: string;
  /** Data no formato AAAA-MM-DD. */
  dataLimiteDevolucao: string;
};

export type DTOConfirmacaoDevolucao = {
  idEmprestimo: number;
  idExemplar: number;
  nomeObra: string;
  atraso: boolean;
  diasAtraso: number;
  destinoExemplar: EstadoOperacional;
};

/** ClienteApiEmprestimos, na Arquitetura (figura 5.1). */
export type ServicoEmprestimos = {
  validarRequisitante: (numeroLeitor: string) => Promise<ApiResult<DTORequisitante>>;
  registarEmprestimo: (idRequisitante: number, idExemplar: number) => Promise<ApiResult<DTOConfirmacaoEmprestimo>>;
  registarDevolucao: (idExemplar: number, danificado: boolean) => Promise<ApiResult<DTOConfirmacaoDevolucao>>;
};
