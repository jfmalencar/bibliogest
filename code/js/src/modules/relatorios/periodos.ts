// Os intervalos do UC10, passo 3. Terminam hoje, porque os relatórios descrevem o que já aconteceu.

export type Predefinido = 'mes' | 'mes_anterior' | 'trimestre' | 'ano_letivo' | 'personalizado';

export const predefinidos: Predefinido[] = ['mes', 'mes_anterior', 'trimestre', 'ano_letivo', 'personalizado'];

const iso = (d: Date) => {
  const dois = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${dois(d.getMonth() + 1)}-${dois(d.getDate())}`;
};

/** O ano letivo começa a 1 de setembro. */
export const intervalo = (tipo: Exclude<Predefinido, 'personalizado'>, hoje = new Date()): [string, string] => {
  const ano = hoje.getFullYear();
  const mes = hoje.getMonth();
  switch (tipo) {
    case 'mes':
      return [iso(new Date(ano, mes, 1)), iso(hoje)];
    case 'mes_anterior':
      return [iso(new Date(ano, mes - 1, 1)), iso(new Date(ano, mes, 0))];
    case 'trimestre':
      return [iso(new Date(ano, mes - (mes % 3), 1)), iso(hoje)];
    case 'ano_letivo':
      return [iso(new Date(mes >= 8 ? ano : ano - 1, 8, 1)), iso(hoje)];
  }
};
