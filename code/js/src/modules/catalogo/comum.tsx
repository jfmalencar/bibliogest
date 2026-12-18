import { CheckCircle2, CircleSlash } from 'lucide-react';

import { useI18n } from '@/shared/hooks/useI18n';

/** UC05: só diz se há exemplares livres, nunca quantos nem quais. */
export const Disponibilidade = ({ livre }: { livre: boolean }) => {
  const { t } = useI18n();
  return livre
    ? <span className='badge text-bg-success d-inline-flex align-items-center gap-1'>
      <CheckCircle2 size={14} aria-hidden='true' />{t('catalogo.livres')}
    </span>
    : <span className='badge text-bg-secondary d-inline-flex align-items-center gap-1'>
      <CircleSlash size={14} aria-hidden='true' />{t('catalogo.sem_livres')}
    </span>;
};
