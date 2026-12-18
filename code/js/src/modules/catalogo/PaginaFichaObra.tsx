import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router';
import { ArrowLeft } from 'lucide-react';

import { Alert } from '@/shared/components/Alert';
import { CapaObra } from '@/shared/components/CapaObra';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoCatalogo } from '@/shared/services/catalogo';
import type { DTOObraConsulta } from '@/shared/services/catalogo/catalogo.types';
import { formatarCodigo } from '@/shared/utils/codigos';
import { mensagemErro } from '@/shared/utils/erros';
import { ReservarObra } from '@/modules/reservas/ReservarObra';

import { Disponibilidade } from './comum';
import { useDescricaoEdicao } from './useDescricaoEdicao';

/** UC05, passos 5 e 6: a ficha da obra, sem identificar os exemplares nem a situação de cada um. */
export const PaginaFichaObra = () => {
  const { t } = useI18n();
  const descrever = useDescricaoEdicao();
  const { idObra } = useParams();
  const { state } = useLocation() as { state: { pesquisa?: string } | null };
  const id = Number(idObra);
  const idValido = Number.isSafeInteger(id) && id > 0;
  const [resposta, setResposta] = useState<{ id: number; obra?: DTOObraConsulta; codigoErro?: string } | null>(null);

  useEffect(() => {
    if (!idValido) return;
    let atual = true;
    servicoCatalogo.obterFicha(id).then((r) => {
      if (atual) setResposta(r.success ? { id, obra: r.data } : { id, codigoErro: r.erro.codigo });
    });
    return () => { atual = false; };
  }, [id, idValido]);

  const atual = resposta?.id === id ? resposta : null;
  const obra = atual?.obra ?? null;
  const codigoErro = idValido ? atual?.codigoErro : 'OBRA_INEXISTENTE';
  const erro = codigoErro ? mensagemErro(t, codigoErro) : null;

  const voltar = (
    <Link to={state?.pesquisa ? `/?${state.pesquisa}` : '/'} className='d-inline-flex align-items-center gap-1 mb-4'>
      <ArrowLeft size={16} aria-hidden='true' />{t('catalogo.voltar')}
    </Link>
  );

  if (erro) return <>{voltar}<Alert variant='danger'>{erro}</Alert></>;
  if (!obra) return voltar;

  const campos: [string, string][] = [
    [t('catalogo.autor'), obra.autor],
    [t('catalogo.editora'), obra.editora],
    [t('catalogo.ano'), String(obra.anoPublicacao)],
    [t('catalogo.categoria'), obra.categoria],
    [obra.tipo === 'LIVRO' ? 'ISBN' : 'ISSN', formatarCodigo(obra.tipo, obra.codigo)],
  ];
  const edicao = descrever(obra);
  if (edicao) campos.push([t(obra.tipo === 'LIVRO' ? 'catalogo.campo_edicao' : 'catalogo.campo_numero'), edicao]);

  return (
    <>
      {voltar}
      <article className='d-flex flex-column flex-sm-row gap-4'>
        <CapaObra capa={obra.capa} tipo={obra.tipo} largura={160} />
        <div className='min-w-0'>
          <p className='text-secondary small mb-1'>{t(obra.tipo === 'LIVRO' ? 'catalogo.livro' : 'catalogo.revista')}</p>
          <h1 className='text-break'>{obra.nomeObra}</h1>
          <div className='mb-3'><Disponibilidade livre={obra.existemExemplaresLivres} /></div>
          <dl className='mb-4'>
            {campos.map(([rotulo, valor]) => (
              <div key={rotulo} className='d-flex gap-2'>
                <dt className='fw-normal text-secondary'>{rotulo}</dt>
                <dd className='mb-1 text-break'>{valor}</dd>
              </div>
            ))}
          </dl>
          <section aria-label={t('reserva.titulo')}>
            <ReservarObra idObra={obra.idObra} existemExemplaresLivres={obra.existemExemplaresLivres} />
          </section>
        </div>
      </article>
    </>
  );
};
