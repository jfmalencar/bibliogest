import type { DTOPagina, TipoObra } from '@/shared/services/catalogo/catalogo.types';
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

/** UC08, passo 3. Datas AAAA-MM-DD. */
export type DTOEmprestimoAtivo = {
  idEmprestimo: number;
  idObra: number;
  nomeObra: string;
  tipoObra: TipoObra;
  capa: string | null;
  dataEmprestimo: string;
  dataLimiteDevolucao: string;
  atrasado: boolean;
  diasAtraso: number;
};

/** UC08, passo 5. [dataDevolucao]: AAAA-MM-DDTHH:MM:SS. */
export type DTOEmprestimoConcluido = {
  idEmprestimo: number;
  idObra: number;
  nomeObra: string;
  tipoObra: TipoObra;
  capa: string | null;
  dataEmprestimo: string;
  dataLimiteDevolucao: string;
  dataDevolucao: string;
  devolvidoComAtraso: boolean;
};

/** ClienteApiEmprestimos, na Arquitetura (figura 5.1). */
export type ServicoEmprestimos = {
  validarRequisitante: (numeroLeitor: string) => Promise<ApiResult<DTORequisitante>>;
  registarEmprestimo: (idRequisitante: number, idExemplar: number) => Promise<ApiResult<DTOConfirmacaoEmprestimo>>;
  registarDevolucao: (idExemplar: number, danificado: boolean) => Promise<ApiResult<DTOConfirmacaoDevolucao>>;
  /** UC08: do requisitante da sessão. */
  listarMeusEmprestimos: () => Promise<ApiResult<DTOEmprestimoAtivo[]>>;
  /** UC08: a [pagina] começa em 0. */
  consultarHistorico: (pagina: number) => Promise<ApiResult<DTOPagina<DTOEmprestimoConcluido>>>;
};
