import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoReservas } from '@/shared/services/reservas';
import type { DTOReserva } from '@/shared/services/reservas/reservas.types';
import { formatarDataHora } from '@/shared/utils/datas';
import { mensagemErro } from '@/shared/utils/erros';

/**
 * As reservas ativas do requisitante e o UC07 -- Cancelar Reserva. A área pessoal completa (UC08) chega
 * noutro incremento; por agora esta página é o ponto de partida do UC07 (passo 1).
 */
export const PaginaReservas = () => {
  const { t } = useI18n();
  const [reservas, setReservas] = useState<DTOReserva[] | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aCancelar, setACancelar] = useState<number | null>(null);
  const [cancelada, setCancelada] = useState<string | null>(null);
  const [versao, setVersao] = useState(0);

  useEffect(() => {
    let atual = true;
    servicoReservas.listarReservas().then((r) => {
      if (!atual) return;
      if (r.success) setReservas(r.data);
      else setErro(mensagemErro(t, r.erro.codigo));
    });
    return () => { atual = false; };
  }, [t, versao]);

  const confirmar = async (reserva: DTOReserva) => {
    setErro(null);
    const r = await servicoReservas.cancelarReserva(reserva.idReserva);
    setACancelar(null);
    if (r.success) setCancelada(reserva.nomeObra);
    else setErro(mensagemErro(t, r.erro.codigo === 'TRANSICAO_INVALIDA' ? 'RESERVA_JA_INATIVA' : r.erro.codigo));
    setVersao((v) => v + 1);
  };

  return (
    <div style={{ maxWidth: 720 }}>
      <h1 className='mb-4'>{t('reservas.titulo')}</h1>
      <div className='d-flex flex-column gap-3' aria-live='polite'>
        {cancelada && <Alert variant='success' title={t('reservas.cancelada')}>{cancelada}</Alert>}
        {erro && <Alert variant='danger'>{erro}</Alert>}
      </div>

      {reservas?.length === 0 && (
        <p className='mt-3'>{t('reservas.nenhuma')} <Link to='/'>{t('reservas.ir_catalogo')}</Link></p>
      )}

      {reservas && reservas.length > 0 && (
        <ul className='list-group mt-3'>
          {reservas.map((reserva) => (
            <li key={reserva.idReserva} className='list-group-item d-flex flex-column gap-2' data-testid='reserva'>
              <div className='d-flex flex-wrap gap-2 align-items-start'>
                <div className='me-auto min-w-0'>
                  <Link to={`/catalogo/${reserva.idObra}`} className='fw-semibold text-break'>{reserva.nomeObra}</Link>
                  <div className='small'><EstadoReserva reserva={reserva} /></div>
                </div>
                {aCancelar !== reserva.idReserva && (
                  <button type='button' className='btn btn-outline-danger btn-sm'
                    onClick={() => { setCancelada(null); setACancelar(reserva.idReserva); }}>
                    {t('reservas.cancelar')}
                  </button>
                )}
              </div>
              {aCancelar === reserva.idReserva && (
                <ConfirmarCancelamento reserva={reserva} onConfirmar={() => confirmar(reserva)}
                  onManter={() => setACancelar(null)} />
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
};

const EstadoReserva = ({ reserva }: { reserva: DTOReserva }) => {
  const { t, lang } = useI18n();
  if (reserva.estado === 'AGUARDANDO_LEVANTAMENTO' && reserva.dataLimiteLevantamento) {
    return (
      <span className='text-success-emphasis'>
        {t('reservas.aguardando', { data: formatarDataHora(reserva.dataLimiteLevantamento, lang) })}
      </span>
    );
  }
  return <span className='text-secondary'>{t('reservas.pendente', { posicao: String(reserva.posicaoFila ?? '') })}</span>;
};

type PropsConfirmar = { reserva: DTOReserva; onConfirmar: () => void; onManter: () => void };

/** UC07, passos 3 e 4; «Manter a reserva» é o cenário 4a. */
const ConfirmarCancelamento = ({ reserva, onConfirmar, onManter }: PropsConfirmar) => {
  const { t } = useI18n();
  const manter = useRef<HTMLButtonElement>(null);

  useEffect(() => manter.current?.focus(), []);

  return (
    <div role='alertdialog' aria-labelledby={`confirmar-${reserva.idReserva}`} className='bg-papel rounded p-3'
      onKeyDown={(ev) => ev.key === 'Escape' && onManter()}>
      <p id={`confirmar-${reserva.idReserva}`} className='mb-2'>
        {t('reservas.confirmar', { obra: reserva.nomeObra })}
        {reserva.estado === 'AGUARDANDO_LEVANTAMENTO' && <> {t('reservas.confirmar_exemplar')}</>}
      </p>
      <div className='d-flex flex-wrap gap-2'>
        <button type='button' className='btn btn-danger btn-sm' onClick={onConfirmar}>{t('reservas.sim_cancelar')}</button>
        <button ref={manter} type='button' className='btn btn-outline-dark btn-sm' onClick={onManter}>
          {t('reservas.manter')}
        </button>
      </div>
    </div>
  );
};
