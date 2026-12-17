import { useI18n, type Lang } from '@/shared/hooks/useI18n';

const idiomas: { codigo: Lang; nome: string }[] = [
  { codigo: 'pt', nome: 'Português' },
  { codigo: 'en', nome: 'English' },
];

export const SeletorIdioma = () => {
  const { lang, setLang, t } = useI18n();

  return (
    <select
      className='form-select form-select-sm w-auto'
      aria-label={t('idioma.titulo')}
      data-testid='seletor-idioma'
      value={lang}
      onChange={(ev) => setLang(ev.target.value as Lang)}
    >
      {idiomas.map(({ codigo, nome }) => <option key={codigo} value={codigo}>{nome}</option>)}
    </select>
  );
};
