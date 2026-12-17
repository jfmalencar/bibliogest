import { createContext, useContext } from 'react';

export type Lang = 'pt' | 'en';

export type I18nState = {
  lang: Lang;
  setLang: (lang: Lang) => void;
  t: (key: string, params?: Record<string, string>) => string;
};

export const I18nContext = createContext<I18nState>({
  lang: 'pt',
  setLang: () => { },
  t: (key) => key,
});

export const useI18n = () => useContext(I18nContext);
