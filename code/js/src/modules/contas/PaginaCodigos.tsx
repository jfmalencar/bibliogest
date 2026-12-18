import { useRef, useState } from 'react';
import { Copy, KeyRound } from 'lucide-react';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoContas } from '@/shared/services/contas';
import type { DTOCodigoAutorizacao } from '@/shared/services/contas/contas.types';
import { formatarDataHora } from '@/shared/utils/datas';
import { mensagemErro } from '@/shared/utils/erros';

/** UC13 -- Emitir Código de Autorização, ao balcão. */
export const PaginaCodigos = () => {
  const { t, lang } = useI18n();
  const [codigo, setCodigo] = useState<DTOCodigoAutorizacao | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [copiado, setCopiado] = useState(false);
  const [aEnviar, setAEnviar] = useState(false);
  const titulo = useRef<HTMLHeadingElement>(null);

  const emitir = async () => {
    setErro(null);
    setCopiado(false);
    setAEnviar(true);
    const r = await servicoContas.emitirCodigo();
    setAEnviar(false);
    if (!r.success) return setErro(mensagemErro(t, r.erro.codigo));
    setCodigo(r.data);
    // Os leitores de ecrã anunciam o código novo.
    setTimeout(() => titulo.current?.focus(), 0);
  };

  const copiar = async () => {
    if (!codigo) return;
    try {
      await navigator.clipboard.writeText(codigo.codigo);
      setCopiado(true);
    } catch {
      setCopiado(false);
    }
  };

  return (
    <div style={{ maxWidth: 560 }}>
      <h1 className='mb-2'>{t('codigos.titulo')}</h1>
      <p className='text-secondary'>{t('codigos.introducao')}</p>

      {codigo && (
        <section className='bg-papel rounded p-4 my-4 text-center' aria-labelledby='codigo-emitido'>
          <h2 id='codigo-emitido' ref={titulo} tabIndex={-1} className='fs-6 text-secondary mb-2'>
            {t('codigos.emitido')}
          </h2>
          <p className='display-6 font-monospace fw-semibold mb-2' data-testid='codigo' style={{ letterSpacing: '0.1em' }}>
            {codigo.codigo}
          </p>
          <p className='mb-3' data-testid='validade'>
            {t('codigos.valido_ate', { data: formatarDataHora(codigo.dataValidade, lang) })}
          </p>
          <button type='button' className='btn btn-outline-dark btn-sm d-inline-flex align-items-center gap-1' onClick={copiar}>
            <Copy size={14} aria-hidden='true' />{t(copiado ? 'codigos.copiado' : 'codigos.copiar')}
          </button>
          <p className='small text-secondary mt-3 mb-0'>{t('codigos.instrucoes')}</p>
        </section>
      )}

      {erro && <div className='my-3'><Alert variant='danger'>{erro}</Alert></div>}

      <button type='button' className='btn btn-dark d-inline-flex align-items-center gap-2' onClick={emitir} disabled={aEnviar}>
        <KeyRound size={18} aria-hidden='true' />{t(codigo ? 'codigos.emitir_outro' : 'codigos.emitir')}
      </button>
    </div>
  );
};
