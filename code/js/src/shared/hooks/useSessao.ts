import { createContext, useContext } from 'react';

import type { ApiResult } from '@/shared/services/http/client';
import type { Sessao } from '@/shared/services/sessao/sessao.types';

export type EstadoSessao = {
  sessao: Sessao | null;
  iniciar: (nomeUtilizador: string, palavraPasse: string) => Promise<ApiResult<Sessao>>;
  terminar: () => Promise<ApiResult<void>>;
};

export const SessaoContext = createContext<EstadoSessao | null>(null);

export const useSessao = () => {
  const contexto = useContext(SessaoContext);
  if (!contexto) throw new Error('useSessao só pode ser usado dentro de SessaoProvider');
  return contexto;
};
