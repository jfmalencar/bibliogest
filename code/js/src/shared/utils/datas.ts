/** Formata uma data AAAA-MM-DD sem a converter de fuso horário. */
export const formatarData = (data: string, idioma: string) => {
  const [ano, mes, dia] = data.split('-').map(Number);
  return new Intl.DateTimeFormat(idioma === 'en' ? 'en-GB' : 'pt-PT', { dateStyle: 'long' })
    .format(new Date(ano, mes - 1, dia));
};

/** Data e hora de um valor AAAA-MM-DDTHH:MM[:SS], na hora de Lisboa em que o servidor o calculou. */
export const formatarDataHora = (dataHora: string, idioma: string) => {
  const [data, hora = '00:00'] = dataHora.split('T');
  const [ano, mes, dia] = data.split('-').map(Number);
  const [horas, minutos] = hora.split(':').map(Number);
  return new Intl.DateTimeFormat(idioma === 'en' ? 'en-GB' : 'pt-PT', { dateStyle: 'long', timeStyle: 'short' })
    .format(new Date(ano, mes - 1, dia, horas, minutos));
};
