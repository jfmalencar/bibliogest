import { useRef, useState, type FormEvent } from 'react';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoEmprestimos } from '@/shared/services/emprestimos';
import type { DTOConfirmacaoDevolucao } from '@/shared/services/emprestimos/emprestimos.types';
import { lerIdentificador, mensagemErro } from '@/shared/utils/erros';

const destinos = {
  DISPONIVEL: 'devolucao.destino_disponivel',
  RESERVADO: 'devolucao.destino_reservado',
  EM_MANUTENCAO: 'devolucao.destino_manutencao',
} as Record<string, string>;

/** UC02 -- Devolver Exemplar (VistaDevolucao). Enter regista; o exemplar danificado assinala-se com Tab e Espaço. */
export const PaginaDevolucao = () => {
  const { t } = useI18n();
  const campoExemplar = useRef<HTMLInputElement>(null);
  const [idExemplar, setIdExemplar] = useState('');
  const [danificado, setDanificado] = useState(false);
  const [confirmacao, setConfirmacao] = useState<DTOConfirmacaoDevolucao | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aEnviar, setAEnviar] = useState(false);

  const registar = async (ev: FormEvent) => {
    ev.preventDefault();
    setErro(null);
    setConfirmacao(null);
    const id = lerIdentificador(idExemplar);
    if (id === null) {
      setErro(t('emprestimo.exemplar_invalido'));
      campoExemplar.current?.select();
      return;
    }

    setAEnviar(true);
    const resultado = await servicoEmprestimos.registarDevolucao(id, danificado);
    setAEnviar(false);
    if (resultado.success) {
      setConfirmacao(resultado.data);
      setIdExemplar('');
      setDanificado(false);
      campoExemplar.current?.focus();
    } else {
      setErro(mensagemErro(t, resultado.erro.codigo));
      campoExemplar.current?.select();
    }
  };

  return (
    <div style={{ maxWidth: 560 }}>
      <h1 className='mb-4'>{t('devolucao.titulo')}</h1>

      <form onSubmit={registar} className='mb-4'>
        <label className='form-label' htmlFor='idExemplar'>{t('emprestimo.exemplar')}</label>
        <div className='d-flex gap-2 mb-2'>
          <input
            ref={campoExemplar}
            id='idExemplar'
            className='form-control'
            inputMode='numeric'
            value={idExemplar}
            onChange={(ev) => setIdExemplar(ev.target.value)}
            autoComplete='off'
            autoFocus
            required
          />
          <button type='submit' className='btn btn-dark' disabled={aEnviar}>{t('devolucao.registar')}</button>
        </div>
        <div className='form-check'>
          <input
            id='danificado'
            type='checkbox'
            className='form-check-input'
            checked={danificado}
            onChange={(ev) => setDanificado(ev.target.checked)}
          />
          <label className='form-check-label' htmlFor='danificado'>{t('devolucao.danificado')}</label>
        </div>
      </form>

      {erro && <Alert variant='danger'>{erro}</Alert>}
      {confirmacao && (
        <div className='d-flex flex-column gap-2'>
          <Alert variant='success' title={t('devolucao.registada')}>{confirmacao.nomeObra}</Alert>
          {confirmacao.atraso && (
            <Alert variant='warning'>
              {t(confirmacao.diasAtraso === 1 ? 'devolucao.atraso_um' : 'devolucao.atraso', {
                dias: String(confirmacao.diasAtraso),
              })}
            </Alert>
          )}
          <Alert variant={confirmacao.destinoExemplar === 'RESERVADO' ? 'info' : 'success'}>
            {t(destinos[confirmacao.destinoExemplar] ?? 'erro.desconhecido')}
          </Alert>
        </div>
      )}
    </div>
  );
};
