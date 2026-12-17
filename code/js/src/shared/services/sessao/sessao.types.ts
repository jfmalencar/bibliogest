import type { ApiResult } from '@/shared/services/http/client';

export type Perfil = 'REQUISITANTE' | 'BIBLIOTECARIO' | 'GESTOR';

export type Sessao = {
  idUtilizador: number;
  nome: string;
  nomeUtilizador: string;
  perfil: Perfil;
};

export type ServicoSessao = {
  /** Sem sessão iniciada, devolve sucesso com `undefined`. */
  obter: () => Promise<ApiResult<Sessao | undefined>>;
  iniciar: (nomeUtilizador: string, palavraPasse: string) => Promise<ApiResult<Sessao>>;
  terminar: () => Promise<ApiResult<void>>;
};
