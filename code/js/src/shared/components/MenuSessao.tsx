import { Link, useNavigate } from 'react-router';

import { useI18n } from '@/shared/hooks/useI18n';
import { useSessao } from '@/shared/hooks/useSessao';
import { useSnackbar } from '@/shared/hooks/useSnackbar';

export const MenuSessao = () => {
  const { sessao, terminar } = useSessao();
  const { showSnackbar } = useSnackbar();
  const { t } = useI18n();
  const navigate = useNavigate();

  if (!sessao) return <Link to='/entrar' className='text-white'>{t('sessao.entrar')}</Link>;

  const sair = async () => {
    const resultado = await terminar();
    if (resultado.success) navigate('/');
    else showSnackbar(t('erro.desconhecido'), 'error');
  };

  return (
    <div className='d-flex flex-wrap align-items-center gap-2' data-testid='menu-sessao'>
      <span>{sessao.nome}</span>
      <button type='button' className='btn btn-sm btn-outline-light' onClick={sair}>{t('sessao.sair')}</button>
    </div>
  );
};
