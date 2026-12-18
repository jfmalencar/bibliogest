/** Formata uma data AAAA-MM-DD sem a converter de fuso horário. */
export const formatarData = (data: string, idioma: string) => {
  const [ano, mes, dia] = data.split('-').map(Number);
  return new Intl.DateTimeFormat(idioma === 'en' ? 'en-GB' : 'pt-PT', { dateStyle: 'long' })
    .format(new Date(ano, mes - 1, dia));
};
