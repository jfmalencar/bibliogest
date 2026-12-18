import type { Formato } from '@/shared/services/relatorios/relatorios.types';

const localeDe = (lang: string) => (lang === 'en' ? 'en-GB' : 'pt-PT');

/** Valores dos relatórios no idioma escolhido. Sem valor (uma divisão por zero) mostra um travessão. */
export const formatarValor = (valor: unknown, formato: Formato | undefined, lang: string, dias: (n: string) => string) => {
  if (valor === null || valor === undefined) return '—';
  if (typeof valor !== 'number') return String(valor);
  const locale = localeDe(lang);
  switch (formato) {
    case 'INTEIRO':
      return new Intl.NumberFormat(locale, { maximumFractionDigits: 0 }).format(valor);
    case 'PERCENTAGEM':
      return new Intl.NumberFormat(locale, { style: 'percent', maximumFractionDigits: 1 }).format(valor);
    case 'DIAS':
      return dias(new Intl.NumberFormat(locale, { maximumFractionDigits: 1 }).format(valor));
    default:
      return new Intl.NumberFormat(locale, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(valor);
  }
};

/** «2026-10» passa a «outubro de 2026». */
export const formatarMes = (mes: string, lang: string) => {
  const [ano, numero] = mes.split('-').map(Number);
  return new Intl.DateTimeFormat(localeDe(lang), { month: 'long', year: 'numeric' }).format(new Date(ano, numero - 1, 1));
};
