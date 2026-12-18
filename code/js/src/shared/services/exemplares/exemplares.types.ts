import type { EstadoOperacional } from '@/shared/services/emprestimos/emprestimos.types';
import type { ApiResult } from '@/shared/services/http/client';

export type EstadoConservacao = 'BOM_ESTADO' | 'DANIFICADO';

/** [data]: AAAA-MM-DDTHH:MM:SS. */
export type DTOAlteracaoEstado = {
  data: string;
  estadoAnterior: EstadoOperacional;
  estadoNovo: EstadoOperacional;
  justificacao: string;
  bibliotecario: string;
};

/** UC09, passo 2. [estadosPermitidos]: os que o Bibliotecário pode escolher a partir do estado atual. */
export type DTOFichaExemplar = {
  idExemplar: number;
  idObra: number;
  nomeObra: string;
  localizacaoEstante: string;
  estadoOperacional: EstadoOperacional;
  estadoConservacao: EstadoConservacao;
  estadosPermitidos: EstadoOperacional[];
  historico: DTOAlteracaoEstado[];
};

/** ClienteApiExemplares, na Arquitetura (figura 5.1). */
export type ServicoExemplares = {
  obterFicha: (idExemplar: number) => Promise<ApiResult<DTOFichaExemplar>>;
  alterarEstado: (idExemplar: number, novoEstado: EstadoOperacional, justificacao: string) => Promise<ApiResult<DTOFichaExemplar>>;
};
