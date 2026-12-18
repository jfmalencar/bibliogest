import { useEffect, useRef, useState, type FormEvent, type KeyboardEvent } from 'react';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoEmprestimos } from '@/shared/services/emprestimos';
import type { DTOConfirmacaoEmprestimo, DTORequisitante } from '@/shared/services/emprestimos/emprestimos.types';
import { formatarData } from '@/shared/utils/datas';
import { lerIdentificador, mensagemErro } from '@/shared/utils/erros';

/**
 * UC01 -- Emprestar Exemplar (VistaEmprestimo). Feita para o balcão: tudo se faz com o teclado (RS03).
 * Enter confirma cada campo e Esc volta ao número de leitor.
 */
export const PaginaEmprestimo = () => {
  const { t, lang } = useI18n();
  const campoLeitor = useRef<HTMLInputElement>(null);
  const campoExemplar = useRef<HTMLInputElement>(null);
  const [numeroLeitor, setNumeroLeitor] = useState('');
  const [requisitante, setRequisitante] = useState<DTORequisitante | null>(null);
  const [idExemplar, setIdExemplar] = useState('');
  const [confirmacao, setConfirmacao] = useState<DTOConfirmacaoEmprestimo | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aEnviar, setAEnviar] = useState(false);

  useEffect(() => {
    (requisitante ? campoExemplar : campoLeitor).current?.focus();
  }, [requisitante]);

  const falhar = (mensagem: string, campo: HTMLInputElement | null) => {
    setErro(mensagem);
    campo?.select();
  };

  const validar = async (ev: FormEvent) => {
    ev.preventDefault();
    setErro(null);
    setConfirmacao(null);
    setAEnviar(true);
    const resultado = await servicoEmprestimos.validarRequisitante(numeroLeitor);
    setAEnviar(false);
    if (resultado.success) setRequisitante(resultado.data);
    else falhar(mensagemErro(t, resultado.erro.codigo), campoLeitor.current);
  };

  const registar = async (ev: FormEvent) => {
    ev.preventDefault();
    if (!requisitante) return;
    setErro(null);
    setConfirmacao(null);
    const id = lerIdentificador(idExemplar);
    if (id === null) return falhar(t('emprestimo.exemplar_invalido'), campoExemplar.current);

    setAEnviar(true);
    const resultado = await servicoEmprestimos.registarEmprestimo(requisitante.idRequisitante, id);
    setAEnviar(false);
    if (!resultado.success) return falhar(mensagemErro(t, resultado.erro.codigo), campoExemplar.current);

    setConfirmacao(resultado.data);
    setRequisitante({ ...requisitante, emprestimosAtivos: requisitante.emprestimosAtivos + 1 });
    setIdExemplar('');
    campoExemplar.current?.focus();
  };

  const mudarRequisitante = () => {
    setRequisitante(null);
    setIdExemplar('');
    setErro(null);
    setConfirmacao(null);
    campoLeitor.current?.select();
  };

  const teclaExemplar = (ev: KeyboardEvent<HTMLInputElement>) => {
    if (ev.key === 'Escape') mudarRequisitante();
  };

  return (
    <div style={{ maxWidth: 560 }}>
      <h1 className='mb-4'>{t('emprestimo.titulo')}</h1>

      <form onSubmit={validar} className='mb-4'>
        <label className='form-label' htmlFor='numeroLeitor'>{t('emprestimo.numero_leitor')}</label>
        <div className='d-flex gap-2'>
          <input
            ref={campoLeitor}
            id='numeroLeitor'
            className='form-control'
            value={numeroLeitor}
            onChange={(ev) => setNumeroLeitor(ev.target.value)}
            readOnly={requisitante !== null}
            autoComplete='off'
            required
          />
          {requisitante
            ? <button type='button' className='btn btn-outline-dark text-nowrap' onClick={mudarRequisitante}>
              {t('emprestimo.mudar_requisitante')}
            </button>
            : <button type='submit' className='btn btn-dark' disabled={aEnviar}>{t('emprestimo.validar')}</button>}
        </div>
      </form>

      {requisitante && (
        <>
          <section className='bg-papel rounded p-3 mb-4' aria-label={t('emprestimo.requisitante')} data-testid='requisitante'>
            <div className='fw-semibold'>{requisitante.nome}</div>
            <div className='small text-secondary'>
              {t('emprestimo.ativos', {
                ativos: String(requisitante.emprestimosAtivos),
                limite: String(requisitante.limiteEmprestimos),
              })}
            </div>
          </section>

          <form onSubmit={registar} className='mb-4'>
            <label className='form-label' htmlFor='idExemplar'>{t('emprestimo.exemplar')}</label>
            <div className='d-flex gap-2'>
              <input
                ref={campoExemplar}
                id='idExemplar'
                className='form-control'
                inputMode='numeric'
                value={idExemplar}
                onChange={(ev) => setIdExemplar(ev.target.value)}
                onKeyDown={teclaExemplar}
                autoComplete='off'
                aria-describedby='ajudaExemplar'
                required
              />
              <button type='submit' className='btn btn-dark' disabled={aEnviar}>{t('emprestimo.registar')}</button>
            </div>
            <div id='ajudaExemplar' className='form-text'>{t('emprestimo.ajuda_exemplar')}</div>
          </form>
        </>
      )}

      {erro && <Alert variant='danger'>{erro}</Alert>}
      {confirmacao && (
        <Alert variant='success' title={t('emprestimo.registado')}>
          {t('emprestimo.confirmacao', {
            obra: confirmacao.nomeObra,
            data: formatarData(confirmacao.dataLimiteDevolucao, lang),
          })}
        </Alert>
      )}
    </div>
  );
};
