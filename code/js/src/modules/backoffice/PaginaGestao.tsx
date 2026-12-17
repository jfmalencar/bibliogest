import { useI18n } from '@/shared/hooks/useI18n';

export const PaginaGestao = () => {
  const { t } = useI18n();

  return (
    <>
      <h1>{t('gestao.titulo')}</h1>
      <p>{t('gestao.descricao')}</p>
    </>
  );
};
