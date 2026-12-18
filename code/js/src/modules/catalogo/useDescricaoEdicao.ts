import { useI18n } from '@/shared/hooks/useI18n';
import type { TipoObra } from '@/shared/services/catalogo/catalogo.types';

type Numero = { tipo: TipoObra; volume: number | null; numero: number | null; edicao: string | null };

/** "Vol. 3, n.º 1" nas revistas e a edição nos livros, quando existe. */
export const useDescricaoEdicao = () => {
  const { t } = useI18n();
  return ({ tipo, volume, numero, edicao }: Numero) =>
    tipo === 'REVISTA'
      ? t('catalogo.volume_numero', { volume: String(volume), numero: String(numero) })
      : edicao ? t('catalogo.edicao', { edicao }) : '';
};
