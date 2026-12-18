import { useEffect, useState, type FormEvent } from 'react';
import { Download, Printer } from 'lucide-react';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoRelatorios } from '@/shared/services/relatorios';
import { tiposRelatorio, type DTORelatorio, type TipoRelatorio } from '@/shared/services/relatorios/relatorios.types';
import { formatarData } from '@/shared/utils/datas';
import { mensagemErro } from '@/shared/utils/erros';

import { formatarMes, formatarValor } from './formatos';
import { GraficoBarras } from './GraficoBarras';
import { intervalo, predefinidos, type Predefinido } from './periodos';

/**
 * UC10 -- Consultar Relatórios de Utilização. O Gestor escolhe o relatório (passo 2) e o período (passo 3);
 * o relatório aparece com indicadores, gráfico e tabela (passo 4) e pode ser exportado (passos 5 e 6).
 */
export const PaginaRelatorios = () => {
  const { t, lang } = useI18n();
  const [tipo, setTipo] = useState<TipoRelatorio>('rotacao');
  const [predefinido, setPredefinido] = useState<Predefinido>('ano_letivo');
  const [[inicio, fim], setPeriodo] = useState(intervalo('ano_letivo'));
  const [relatorio, setRelatorio] = useState<DTORelatorio | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [erroExportacao, setErroExportacao] = useState<string | null>(null);
  const [pedido, setPedido] = useState(0);

  useEffect(() => {
    let atual = true;
    servicoRelatorios.gerar(tipo, inicio, fim).then((r) => {
      if (!atual) return;
      setErroExportacao(null);
      if (r.success) {
        setRelatorio(r.data);
        setErro(null);
      } else {
        setRelatorio(null);
        setErro(mensagemErro(t, r.erro.codigo));
      }
    });
    return () => { atual = false; };
    // pedido: «Atualizar» volta a pedir o mesmo relatório.
  }, [tipo, inicio, fim, t, pedido]);

  const escolherPeriodo = (novo: Predefinido) => {
    setPredefinido(novo);
    if (novo !== 'personalizado') setPeriodo(intervalo(novo));
  };

  const aplicarDatas = (ev: FormEvent<HTMLFormElement>) => {
    ev.preventDefault();
    const dados = new FormData(ev.currentTarget);
    setPeriodo([String(dados.get('inicio')), String(dados.get('fim'))]);
    setPedido((n) => n + 1);
  };

  const exportarCsv = async () => {
    setErroExportacao(null);
    const r = await servicoRelatorios.exportarCsv(tipo, inicio, fim, lang);
    if (!r.success) return setErroExportacao(t('erro.EXPORTACAO_FALHOU'));
    const endereco = URL.createObjectURL(r.data.conteudo);
    const ligacao = document.createElement('a');
    ligacao.href = endereco;
    ligacao.download = r.data.nome;
    ligacao.click();
    setTimeout(() => URL.revokeObjectURL(endereco), 1000);
  };

  const valor = (coluna: string, v: unknown) =>
    coluna === 'mes' && typeof v === 'string'
      ? formatarMes(v, lang)
      : formatarValor(v, relatorio?.formatos[coluna], lang, (n) => t('relatorio.dias', { dias: n }));

  const titulo = t(`relatorio.tipo.${tipo}`);
  const periodoTexto = t('relatorio.periodo_texto', { inicio: formatarData(inicio, lang), fim: formatarData(fim, lang) });

  return (
    <div style={{ maxWidth: 960 }}>
      <h1 className='mb-4 nao-imprimir'>{t('relatorio.titulo')}</h1>

      <div className='nao-imprimir'>
        <div className='btn-group flex-wrap mb-3' role='radiogroup' aria-label={t('relatorio.escolher')}>
          {tiposRelatorio.map((opcao) => (
            <button key={opcao} type='button' role='radio' aria-checked={tipo === opcao}
              className={`btn btn-sm ${tipo === opcao ? 'btn-dark' : 'btn-outline-dark'}`} onClick={() => setTipo(opcao)}>
              {t(`relatorio.tipo.${opcao}`)}
            </button>
          ))}
        </div>

        <div className='d-flex flex-wrap gap-3 align-items-end mb-4'>
          <div>
            <label htmlFor='periodo' className='form-label small'>{t('relatorio.periodo')}</label>
            <select id='periodo' className='form-select form-select-sm' value={predefinido}
              onChange={(ev) => escolherPeriodo(ev.target.value as Predefinido)}>
              {predefinidos.map((p) => <option key={p} value={p}>{t(`relatorio.predefinido.${p}`)}</option>)}
            </select>
          </div>
          {predefinido === 'personalizado'
            ? (
              <form className='d-flex flex-wrap gap-2 align-items-end' onSubmit={aplicarDatas}>
                <div>
                  <label htmlFor='inicio' className='form-label small'>{t('relatorio.inicio')}</label>
                  <input id='inicio' name='inicio' type='date' className='form-control form-control-sm' defaultValue={inicio} required />
                </div>
                <div>
                  <label htmlFor='fim' className='form-label small'>{t('relatorio.fim')}</label>
                  <input id='fim' name='fim' type='date' className='form-control form-control-sm' defaultValue={fim} required />
                </div>
                <button type='submit' className='btn btn-dark btn-sm'>{t('relatorio.aplicar')}</button>
              </form>
            )
            : <p className='small text-secondary mb-1' data-testid='periodo'>{periodoTexto}</p>}
        </div>
      </div>

      {erro && <Alert variant='danger'>{erro}</Alert>}

      {relatorio && (
        <section aria-labelledby='titulo-relatorio' aria-live='polite'>
          <h2 id='titulo-relatorio' className='fs-4 mb-1'>{titulo}</h2>
          <p className='small text-secondary'>{t(`relatorio.descricao.${tipo}`)}</p>
          <p className='so-impressao small'>{periodoTexto}</p>

          {relatorio.semDados
            ? <Alert title={t('relatorio.sem_dados')}>{t('relatorio.sem_dados_dica')}</Alert>
            : (
              <>
                <div className='d-flex flex-wrap gap-3 mb-4'>
                  {relatorio.indicadores.map((i) => (
                    <div key={i.chave} className='indicador bg-papel rounded p-3' data-testid={`indicador-${i.chave}`}>
                      <div className='small text-secondary'>{t(`relatorio.campo.${i.chave}`)}</div>
                      <div className='fs-4 fw-semibold'>
                        {formatarValor(i.valor, i.formato, lang, (n) => t('relatorio.dias', { dias: n }))}
                      </div>
                    </div>
                  ))}
                </div>

                {relatorio.grafico && (
                  <GraficoBarras
                    descricao={t('relatorio.grafico_descricao', {
                      valor: t(`relatorio.campo.${relatorio.grafico.valor}`),
                      rotulo: t(`relatorio.campo.${relatorio.grafico.rotulo}`),
                    })}
                    barras={relatorio.linhas.map((l) => ({
                      rotulo: valor(relatorio.grafico!.rotulo, l[relatorio.grafico!.rotulo]),
                      valor: Number(l[relatorio.grafico!.valor] ?? 0),
                      texto: valor(relatorio.grafico!.valor, l[relatorio.grafico!.valor]),
                    }))}
                  />
                )}

                <div className='table-responsive'>
                  <table className='table table-sm tabela-relatorio' data-testid='tabela-relatorio'>
                    <caption className='visually-hidden'>{titulo}</caption>
                    <thead>
                      <tr>
                        {relatorio.colunas.map((c) => (
                          <th key={c} scope='col' className={relatorio.formatos[c] ? 'text-end' : undefined}>
                            {t(`relatorio.campo.${c}`)}
                          </th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {relatorio.linhas.map((linha, i) => (
                        <tr key={i}>
                          {relatorio.colunas.map((c) => (
                            <td key={c} className={relatorio.formatos[c] ? 'text-end' : c === 'obra' ? 'text-break' : undefined}>
                              {valor(c, linha[c])}
                            </td>
                          ))}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                <div className='d-flex flex-wrap gap-2 nao-imprimir'>
                  <button type='button' className='btn btn-outline-dark btn-sm d-inline-flex align-items-center gap-1'
                    onClick={exportarCsv}>
                    <Download size={16} aria-hidden='true' />{t('relatorio.exportar_csv')}
                  </button>
                  <button type='button' className='btn btn-outline-dark btn-sm d-inline-flex align-items-center gap-1'
                    onClick={() => window.print()}>
                    <Printer size={16} aria-hidden='true' />{t('relatorio.exportar_pdf')}
                  </button>
                </div>
                {erroExportacao && <div className='mt-3'><Alert variant='danger'>{erroExportacao}</Alert></div>}
              </>
            )}
        </section>
      )}
    </div>
  );
};
