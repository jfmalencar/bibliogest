type Barra = { rotulo: string; valor: number; texto: string };

type Props = { barras: Barra[]; descricao: string };

/**
 * Barras horizontais de uma só série: uma cor, o valor escrito no fim de cada barra e sem legenda. A tabela
 * por baixo tem os mesmos números e é a versão acessível; o gráfico é uma imagem com uma descrição.
 */
export const GraficoBarras = ({ barras, descricao }: Props) => {
  const maximo = Math.max(0, ...barras.map((b) => b.valor));
  return (
    <figure className='grafico-barras mb-4' role='img' aria-label={descricao} data-testid='grafico'>
      {barras.map((barra) => (
        <div key={barra.rotulo} className='grafico-linha' aria-hidden='true'>
          <span className='grafico-rotulo text-truncate' title={barra.rotulo}>{barra.rotulo}</span>
          <span className='grafico-pista'>
            <span className='grafico-barra' style={{ width: maximo > 0 ? `${(barra.valor / maximo) * 100}%` : 0 }} />
            <span className='grafico-valor'>{barra.texto}</span>
            <span className='grafico-dica' role='tooltip'>{barra.rotulo}: {barra.texto}</span>
          </span>
        </div>
      ))}
    </figure>
  );
};
