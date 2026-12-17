import { Link } from 'react-router';

import { useI18n } from '@/shared/hooks/useI18n';

export const PaginaNaoEncontrada = () => {
  const { t } = useI18n();

  return (
    <>
      <h1>{t('erro.pagina_nao_encontrada')}</h1>
      <p>{t('erro.pagina_nao_encontrada_descricao')}</p>
      <Link to='/'>{t('erro.voltar_inicio')}</Link>
    </>
  );
};
