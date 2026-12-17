import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';

export const PaginaInicial = () => {
  const { t } = useI18n();

  return (
    <>
      <h1>{t('inicio.titulo')}</h1>
      <p className='lead'>{t('inicio.descricao')}</p>
      <Alert>{t('inicio.em_desenvolvimento')}</Alert>
    </>
  );
};
