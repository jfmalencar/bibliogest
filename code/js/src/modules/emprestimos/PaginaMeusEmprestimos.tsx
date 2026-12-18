import { useEffect, useState } from 'react';
import { Link } from 'react-router';

import { Alert } from '@/shared/components/Alert';
import { CapaObra } from '@/shared/components/CapaObra';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoEmprestimos } from '@/shared/services/emprestimos';
import type { DTOEmprestimoAtivo, DTOEmprestimoConcluido } from '@/shared/services/emprestimos/emprestimos.types';
import { formatarData } from '@/shared/utils/datas';
import { mensagemErro } from '@/shared/utils/erros';

type Historico = { itens: DTOEmprestimoConcluido[]; total: number; pagina: number };

/**
 * UC08 -- Consultar Empréstimos e Histórico. Primeiro os empréstimos ativos (passos 2 e 3); o histórico
 * só é pedido quando o leitor o escolhe (passo 4) e vem paginado, dos mais recentes para os mais antigos.
 */
export const PaginaMeusEmprestimos = () => {
  const { t, lang } = useI18n();
  const [ativos, setAtivos] = useState<DTOEmprestimoAtivo[] | null>(null);
  const [historico, setHistorico] = useState<Historico | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aCarregar, setACarregar] = useState(false);

  useEffect(() => {
    let atual = true;
    servicoEmprestimos.listarMeusEmprestimos().then((r) => {
      if (!atual) return;
      if (r.success) setAtivos(r.data);
      else setErro(mensagemErro(t, r.erro.codigo));
    });
    return () => { atual = false; };
  }, [t]);

  const carregarHistorico = async (pagina: number) => {
    setACarregar(true);
    const r = await servicoEmprestimos.consultarHistorico(pagina);
    setACarregar(false);
    if (!r.success) return setErro(mensagemErro(t, r.erro.codigo));
    setHistorico((anterior) => ({
      itens: [...(pagina > 0 && anterior ? anterior.itens : []), ...r.data.itens],
      total: r.data.total,
      pagina,
    }));
  };

  const data = (valor: string) => formatarData(valor.slice(0, 10), lang);

  return (
    <div style={{ maxWidth: 720 }}>
      <h1 className='mb-4'>{t('meus.titulo')}</h1>
      {erro && <Alert variant='danger'>{erro}</Alert>}

      <section aria-labelledby='titulo-ativos' className='mb-5'>
        <h2 id='titulo-ativos' className='fs-5'>{t('meus.ativos')}</h2>
        {ativos?.length === 0 && <p data-testid='sem-ativos'>{t('meus.sem_ativos')}</p>}
        {ativos && ativos.length > 0 && (
          <ul className='list-unstyled d-flex flex-column gap-3'>
            {ativos.map((e) => (
              <li key={e.idEmprestimo} className='d-flex gap-3 align-items-start' data-testid='emprestimo-ativo'>
                <CapaObra capa={e.capa} tipo={e.tipoObra} largura={48} />
                <div className='min-w-0'>
                  <Link to={`/catalogo/${e.idObra}`} className='fw-semibold text-break'>{e.nomeObra}</Link>
                  <div className='small text-secondary'>
                    {t('meus.emprestado_em', { data: data(e.dataEmprestimo) })}
                  </div>
                  <div className={e.atrasado ? 'small fw-semibold text-danger' : 'small'}>
                    {e.atrasado
                      ? t(e.diasAtraso === 1 ? 'meus.atrasado_um' : 'meus.atrasado', {
                        data: data(e.dataLimiteDevolucao), dias: String(e.diasAtraso),
                      })
                      : t('meus.devolver_ate', { data: data(e.dataLimiteDevolucao) })}
                  </div>
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>

      <section aria-labelledby='titulo-historico'>
        <h2 id='titulo-historico' className='fs-5'>{t('meus.historico')}</h2>
        {!historico && (
          <button type='button' className='btn btn-outline-dark' onClick={() => carregarHistorico(0)} disabled={aCarregar}>
            {t('meus.ver_historico')}
          </button>
        )}
        {historico?.total === 0 && <p data-testid='sem-historico'>{t('meus.sem_historico')}</p>}
        {historico && historico.total > 0 && (
          <>
            <ul className='list-group mb-3'>
              {historico.itens.map((e) => (
                <li key={e.idEmprestimo} className='list-group-item' data-testid='emprestimo-concluido'>
                  <Link to={`/catalogo/${e.idObra}`} className='fw-semibold text-break'>{e.nomeObra}</Link>
                  <div className='small text-secondary'>
                    {t('meus.periodo', { inicio: data(e.dataEmprestimo), fim: data(e.dataDevolucao) })}
                    {e.devolvidoComAtraso && <> · <span className='text-danger'>{t('meus.com_atraso')}</span></>}
                  </div>
                </li>
              ))}
            </ul>
            {historico.itens.length < historico.total && (
              <button type='button' className='btn btn-outline-dark btn-sm' disabled={aCarregar}
                onClick={() => carregarHistorico(historico.pagina + 1)}>
                {t('meus.mais')}
              </button>
            )}
          </>
        )}
      </section>
    </div>
  );
};
