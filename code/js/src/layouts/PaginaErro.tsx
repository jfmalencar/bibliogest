import { Link } from 'react-router';

import { useI18n } from '@/shared/hooks/useI18n';

export const PaginaErro = () => {
  const { t } = useI18n();

  return (
    <main className='container py-5'>
      <h1>{t('erro.titulo')}</h1>
      <p>{t('erro.desconhecido')}</p>
      <Link to='/' reloadDocument>{t('erro.voltar_inicio')}</Link>
    </main>
  );
};
