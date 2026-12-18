import { useRef, useState, type FormEvent } from 'react';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import type { EstadoOperacional } from '@/shared/services/emprestimos/emprestimos.types';
import { servicoExemplares } from '@/shared/services/exemplares';
import type { DTOFichaExemplar } from '@/shared/services/exemplares/exemplares.types';
import { formatarDataHora } from '@/shared/utils/datas';
import { lerIdentificador, mensagemErro } from '@/shared/utils/erros';

/** Porque é que um exemplar sem estados permitidos não pode mudar aqui (cenários 4a e 4b). */
const semAlteracao: Partial<Record<EstadoOperacional, string>> = {
  EMPRESTADO: 'exemplares.sem_alteracao_emprestado',
  RESERVADO: 'exemplares.sem_alteracao_reservado',
  PERDIDO: 'exemplares.sem_alteracao_perdido',
};

/** UC09 -- Gerir Estado dos Exemplares. */
export const PaginaExemplares = () => {
  const { t, lang } = useI18n();
  const campoId = useRef<HTMLInputElement>(null);
  const [idTexto, setIdTexto] = useState('');
  const [ficha, setFicha] = useState<DTOFichaExemplar | null>(null);
  const [novoEstado, setNovoEstado] = useState<EstadoOperacional | ''>('');
  const [justificacao, setJustificacao] = useState('');
  const [erro, setErro] = useState<string | null>(null);
  const [confirmacao, setConfirmacao] = useState<string | null>(null);
  const [aEnviar, setAEnviar] = useState(false);

  const procurar = async (ev: FormEvent) => {
    ev.preventDefault();
    setErro(null);
    setConfirmacao(null);
    const id = lerIdentificador(idTexto);
    if (id === null) return setErro(t('emprestimo.exemplar_invalido'));
    const r = await servicoExemplares.obterFicha(id);
    if (!r.success) {
      setFicha(null);
      setErro(mensagemErro(t, r.erro.codigo));
      campoId.current?.select();
      return;
    }
    setFicha(r.data);
    setNovoEstado('');
    setJustificacao('');
  };

  const alterar = async (ev: FormEvent) => {
    ev.preventDefault();
    if (!ficha || !novoEstado) return;
    setErro(null);
    setConfirmacao(null);
    setAEnviar(true);
    const r = await servicoExemplares.alterarEstado(ficha.idExemplar, novoEstado, justificacao);
    setAEnviar(false);
    if (!r.success) {
      const codigo = r.erro.codigo === 'TRANSICAO_INVALIDA' ? 'ESTADO_EXEMPLAR_NAO_PERMITIDO' : r.erro.codigo;
      return setErro(mensagemErro(t, codigo));
    }
    setFicha(r.data);
    setNovoEstado('');
    setJustificacao('');
    setConfirmacao(r.data.estadoOperacional === 'RESERVADO' && novoEstado === 'DISPONIVEL'
      ? t('exemplares.reparado_reservado')
      : t('exemplares.alterado', { estado: t(`estado.${r.data.estadoOperacional}`) }));
  };

  return (
    <div style={{ maxWidth: 720 }}>
      <h1 className='mb-4'>{t('exemplares.titulo')}</h1>

      <form onSubmit={procurar} className='mb-4'>
        <label htmlFor='idExemplar' className='form-label'>{t('emprestimo.exemplar')}</label>
        <div className='d-flex gap-2'>
          <input ref={campoId} id='idExemplar' className='form-control' inputMode='numeric' value={idTexto}
            onChange={(ev) => setIdTexto(ev.target.value)} autoComplete='off' autoFocus required />
          <button type='submit' className='btn btn-dark'>{t('exemplares.procurar')}</button>
        </div>
      </form>

      {confirmacao && <div className='mb-3'><Alert variant='success'>{confirmacao}</Alert></div>}
      {erro && <div className='mb-3'><Alert variant='danger'>{erro}</Alert></div>}

      {ficha && (
        <>
          <section className='bg-papel rounded p-3 mb-4' aria-label={t('exemplares.ficha')} data-testid='ficha-exemplar'>
            <div className='fw-semibold text-break'>{ficha.nomeObra}</div>
            <dl className='small mb-0 mt-2'>
              {[
                [t('catalogacao.identificador'), String(ficha.idExemplar)],
                [t('catalogacao.localizacao'), ficha.localizacaoEstante],
                [t('exemplares.estado'), t(`estado.${ficha.estadoOperacional}`)],
                [t('exemplares.conservacao'), t(`conservacao.${ficha.estadoConservacao}`)],
              ].map(([rotulo, valor]) => (
                <div key={rotulo} className='d-flex gap-2'>
                  <dt className='fw-normal text-secondary'>{rotulo}</dt>
                  <dd className='mb-0' data-testid={rotulo === t('exemplares.estado') ? 'estado-exemplar' : undefined}>{valor}</dd>
                </div>
              ))}
            </dl>
          </section>

          {ficha.estadosPermitidos.length === 0
            ? <p>{t(semAlteracao[ficha.estadoOperacional] ?? 'exemplares.sem_alteracao_perdido')}</p>
            : (
              <form onSubmit={alterar} className='d-flex flex-column gap-3 mb-4'>
                <fieldset>
                  <legend className='form-label fs-6'>{t('exemplares.novo_estado')}</legend>
                  {ficha.estadosPermitidos.map((estado) => (
                    <div key={estado} className='form-check'>
                      <input id={`estado-${estado}`} type='radio' name='novoEstado' className='form-check-input'
                        checked={novoEstado === estado} onChange={() => setNovoEstado(estado)} required />
                      <label htmlFor={`estado-${estado}`} className='form-check-label'>
                        {t(estado === 'DISPONIVEL' ? 'exemplares.terminar_manutencao' : `estado.${estado}`)}
                      </label>
                    </div>
                  ))}
                </fieldset>
                <div>
                  <label htmlFor='justificacao' className='form-label'>{t('exemplares.justificacao')}</label>
                  <textarea id='justificacao' className='form-control' rows={2} maxLength={500} required
                    value={justificacao} onChange={(ev) => setJustificacao(ev.target.value)} />
                </div>
                <div>
                  <button type='submit' className='btn btn-dark' disabled={aEnviar || !novoEstado || !justificacao.trim()}>
                    {t('exemplares.alterar')}
                  </button>
                </div>
              </form>
            )}

          <section aria-labelledby='titulo-historico-exemplar'>
            <h2 id='titulo-historico-exemplar' className='fs-5'>{t('exemplares.historico')}</h2>
            {ficha.historico.length === 0
              ? <p className='text-secondary'>{t('exemplares.sem_historico')}</p>
              : (
                <div className='table-responsive'>
                  <table className='table table-sm'>
                    <thead>
                      <tr>
                        <th scope='col'>{t('exemplares.data')}</th>
                        <th scope='col'>{t('exemplares.alteracao')}</th>
                        <th scope='col'>{t('exemplares.justificacao')}</th>
                        <th scope='col'>{t('exemplares.por')}</th>
                      </tr>
                    </thead>
                    <tbody>
                      {ficha.historico.map((a, i) => (
                        <tr key={i} data-testid='alteracao'>
                          <td className='text-nowrap'>{formatarDataHora(a.data, lang)}</td>
                          <td>{t(`estado.${a.estadoAnterior}`)} → {t(`estado.${a.estadoNovo}`)}</td>
                          <td className='text-break'>{a.justificacao}</td>
                          <td>{a.bibliotecario}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
          </section>
        </>
      )}
    </div>
  );
};
