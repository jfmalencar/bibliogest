import { useEffect, useState } from 'react';
import { Link } from 'react-router';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { useSessao } from '@/shared/hooks/useSessao';
import { servicoReservas } from '@/shared/services/reservas';
import type { DTOConfirmacaoReserva } from '@/shared/services/reservas/reservas.types';
import { mensagemErro } from '@/shared/utils/erros';

type Props = { idObra: number; existemExemplaresLivres: boolean };

/**
 * UC03 -- Reservar Obra Bibliográfica (VistaReserva), na ficha da obra. Só aparece a opção de reservar
 * quando não há exemplares livres; o backend volta a verificá-lo (cenário 2a).
 */
export const ReservarObra = ({ idObra, existemExemplaresLivres }: Props) => {
  const { t } = useI18n();
  const { sessao } = useSessao();
  const requisitante = sessao?.perfil === 'REQUISITANTE';
  const [jaReservada, setJaReservada] = useState<boolean | null>(null);
  const [confirmacao, setConfirmacao] = useState<DTOConfirmacaoReserva | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aEnviar, setAEnviar] = useState(false);

  useEffect(() => {
    if (!requisitante) return;
    let atual = true;
    servicoReservas.listarReservas().then((r) => {
      if (atual) setJaReservada(r.success && r.data.some((reserva) => reserva.idObra === idObra));
    });
    return () => { atual = false; };
  }, [idObra, requisitante]);

  if (existemExemplaresLivres) {
    return <p className='small text-secondary mb-0'>{t('reserva.ha_livres')}</p>;
  }
  if (!sessao) {
    return (
      <p className='mb-0'>
        {t('reserva.sem_livres')}{' '}
        <Link to='/entrar' state={{ origem: `/catalogo/${idObra}` }}>{t('reserva.entrar_para_reservar')}</Link>
      </p>
    );
  }
  if (!requisitante) return null;

  const reservar = async () => {
    setErro(null);
    setAEnviar(true);
    const r = await servicoReservas.reservarObra(idObra);
    setAEnviar(false);
    if (r.success) return setConfirmacao(r.data);
    const codigo = r.erro.codigo === 'CONTA_INATIVA' ? 'RESERVA_CONTA_SUSPENSA' : r.erro.codigo;
    setErro(mensagemErro(t, codigo));
    if (r.erro.codigo === 'RESERVA_DUPLICADA') setJaReservada(true);
  };

  if (confirmacao) {
    return (
      <Alert variant='success' title={t('reserva.registada')}>
        {t('reserva.posicao', { posicao: String(confirmacao.posicaoFila) })}{' '}
        <Link to='/reservas'>{t('reserva.ver_reservas')}</Link>
      </Alert>
    );
  }

  return (
    <div className='d-flex flex-column gap-2 align-items-start'>
      {jaReservada
        ? <p className='mb-0'>{t('reserva.ja_reservada')} <Link to='/reservas'>{t('reserva.ver_reservas')}</Link></p>
        : (
          <>
            <p className='mb-0 small'>{t('reserva.explicacao')}</p>
            <button type='button' className='btn btn-dark' onClick={reservar} disabled={aEnviar || jaReservada === null}>
              {t('reserva.reservar')}
            </button>
          </>
        )}
      {erro && <Alert variant='danger'>{erro}</Alert>}
    </div>
  );
};
