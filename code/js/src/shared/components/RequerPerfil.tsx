import type { ReactNode } from 'react';
import { Link, Navigate, useLocation } from 'react-router';

import { useI18n } from '@/shared/hooks/useI18n';
import { useSessao } from '@/shared/hooks/useSessao';
import type { Perfil } from '@/shared/services/sessao/sessao.types';

type Props = {
  perfis: Perfil[];
  children: ReactNode;
};

/** Só evita mostrar páginas inúteis: quem protege as operações é o backend. */
export const RequerPerfil = ({ perfis, children }: Props) => {
  const { sessao } = useSessao();
  const { pathname, search } = useLocation();
  const { t } = useI18n();

  if (!sessao) return <Navigate to='/entrar' state={{ origem: pathname + search }} replace />;
  if (perfis.includes(sessao.perfil)) return children;

  return (
    <main className='container py-5'>
      <h1>{t('erro.acesso_negado')}</h1>
      <p>{t('erro.acesso_negado_descricao')}</p>
      <Link to='/'>{t('erro.voltar_inicio')}</Link>
    </main>
  );
};
