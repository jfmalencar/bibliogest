import { useEffect, useState, type ReactNode } from 'react';

import translations from '@/assets/translations.json';
import { I18nContext, type Lang } from '@/shared/hooks/useI18n';

const CHAVE = 'bibliogest.idioma';

const lerIdioma = (): Lang => {
  try {
    return localStorage.getItem(CHAVE) === 'en' ? 'en' : 'pt';
  } catch {
    return 'pt';
  }
};

export function I18nProvider({ children }: { children: ReactNode }) {
  const [lang, setLang] = useState<Lang>(lerIdioma);

  useEffect(() => {
    document.documentElement.lang = lang;
    try {
      localStorage.setItem(CHAVE, lang);
    } catch {
      // Sem armazenamento local, o idioma mantém-se só durante a visita.
    }
  }, [lang]);

  const t = (key: string, params: Record<string, string> = {}) => {
    const textos: Record<string, string> = translations[lang];
    return Object.entries(params).reduce(
      (texto, [nome, valor]) => texto.replaceAll(`{{${nome}}}`, valor),
      textos[key] ?? key,
    );
  };

  return <I18nContext value={{ lang, setLang, t }}>{children}</I18nContext>;
}
