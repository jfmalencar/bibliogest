import { useEffect, useState, type ReactNode } from 'react';

import { SessaoContext, type EstadoSessao } from '@/shared/hooks/useSessao';
import { servicoSessao } from '@/shared/services/sessao';
import type { Sessao } from '@/shared/services/sessao/sessao.types';

export const SessaoProvider = ({ children }: { children: ReactNode }) => {
  // undefined enquanto não se sabe se há sessão.
  const [sessao, setSessao] = useState<Sessao | null | undefined>(undefined);

  useEffect(() => {
    let ativo = true;
    servicoSessao.obter().then((resultado) => {
      if (ativo) setSessao((resultado.success && resultado.data) || null);
    });
    return () => { ativo = false; };
  }, []);

  if (sessao === undefined) return null;

  const iniciar: EstadoSessao['iniciar'] = async (nomeUtilizador, palavraPasse) => {
    const resultado = await servicoSessao.iniciar(nomeUtilizador, palavraPasse);
    if (resultado.success) setSessao(resultado.data);
    return resultado;
  };

  const terminar: EstadoSessao['terminar'] = async () => {
    const resultado = await servicoSessao.terminar();
    if (resultado.success) setSessao(null);
    return resultado;
  };

  return <SessaoContext value={{ sessao, iniciar, terminar }}>{children}</SessaoContext>;
};
