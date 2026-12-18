import { useEffect, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router';
import { Search } from 'lucide-react';

import { Alert } from '@/shared/components/Alert';
import { CapaObra } from '@/shared/components/CapaObra';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoCatalogo } from '@/shared/services/catalogo';
import type { DTOObraConsulta, DTOPagina } from '@/shared/services/catalogo/catalogo.types';
import { mensagemErro } from '@/shared/utils/erros';

import { Disponibilidade } from './comum';
import { useDescricaoEdicao } from './useDescricaoEdicao';

type Estado =
  | { fase: 'erro'; mensagem: string }
  | { fase: 'pronto'; resultado: DTOObraConsulta[]; total: number; pagina: number; paginas: number };

/**
 * UC05 -- Consultar Catálogo Público (VistaCatalogo). Os critérios ficam no endereço, para que voltar
 * atrás a partir da ficha de uma obra mostre a mesma pesquisa e para que a pesquisa se possa partilhar.
 * RS04: um só campo de pesquisa; os filtros ficam por baixo, como opção secundária.
 */
export const PaginaInicial = () => {
  const { t } = useI18n();
  const descrever = useDescricaoEdicao();
  const [parametros, setParametros] = useSearchParams();

  // Os critérios mudam logo na página e o endereço segue-os, porque a navegação do router termina um pouco
  // depois. emCurso guarda os endereços pedidos e ainda não aplicados; um endereço que não está lá veio de
  // fora (voltar atrás no navegador, ligação partilhada) e passa a mandar.
  const urlAtual = parametros.toString();
  const [url, setUrl] = useState({ pedido: urlAtual, vista: urlAtual, emCurso: [] as string[] });
  if (urlAtual !== url.vista) {
    const i = url.emCurso.indexOf(urlAtual);
    setUrl(i >= 0
      ? { ...url, vista: urlAtual, emCurso: url.emCurso.slice(i + 1) }
      : { pedido: urlAtual, vista: urlAtual, emCurso: [] });
  }
  const criterios = new URLSearchParams(url.pedido);
  const texto = criterios.get('q') ?? '';
  const categoria = criterios.get('categoria') ?? '';
  const soDisponiveis = criterios.get('disponivel') === '1';
  const pagina = Math.max(0, Number(criterios.get('pagina') ?? '1') - 1) || 0;

  const [rascunho, setRascunho] = useState(texto);
  const [textoAnterior, setTextoAnterior] = useState(texto);
  const [categorias, setCategorias] = useState<string[]>([]);
  // A pesquisa a que o resultado responde: enquanto for diferente da atual, a nova está a carregar.
  const chave = JSON.stringify([texto, categoria, soDisponiveis, pagina]);
  const [resposta, setResposta] = useState<{ chave: string; estado: Estado } | null>(null);
  const estado = resposta?.chave === chave ? resposta.estado : null;

  // Voltar atrás no navegador muda o texto no endereço: o campo acompanha-o.
  if (texto !== textoAnterior) {
    setTextoAnterior(texto);
    setRascunho(texto);
  }

  useEffect(() => {
    servicoCatalogo.categorias().then((r) => r.success && setCategorias(r.data));
  }, []);

  useEffect(() => {
    let atual = true;
    servicoCatalogo.pesquisar({ texto, categoria, soDisponiveis, pagina }).then((r) => {
      if (!atual) return;
      if (!r.success) return setResposta({ chave, estado: { fase: 'erro', mensagem: mensagemErro(t, r.erro.codigo) } });
      const { itens, total, tamanho }: DTOPagina<DTOObraConsulta> = r.data;
      const paginas = Math.max(1, Math.ceil(total / tamanho));
      setResposta({ chave, estado: { fase: 'pronto', resultado: itens, total, pagina, paginas } });
    });
    return () => { atual = false; };
  }, [chave, texto, categoria, soDisponiveis, pagina, t]);

  /** Muda critérios e volta sempre à primeira página. */
  /** Muda critérios e volta sempre à primeira página. */
  const alterar = (alteracoes: Record<string, string>) => {
    const novos = new URLSearchParams(url.pedido);
    Object.entries(alteracoes).forEach(([chave, valor]) => (valor ? novos.set(chave, valor) : novos.delete(chave)));
    if (!('pagina' in alteracoes)) novos.delete('pagina');
    const pedido = novos.toString();
    if (pedido === url.pedido) return;
    setUrl({ ...url, pedido, emCurso: [...url.emCurso, pedido] });
    setParametros(novos);
  };

  const pesquisar = (ev: FormEvent) => {
    ev.preventDefault();
    alterar({ q: rascunho.trim() });
  };

  return (
    <>
      <h1>{t('inicio.titulo')}</h1>
      <p className='lead'>{t('inicio.descricao')}</p>

      <form role='search' onSubmit={pesquisar} className='mb-2'>
        <label htmlFor='pesquisa' className='form-label'>{t('catalogo.pesquisar_rotulo')}</label>
        <div className='input-group'>
          <input id='pesquisa' type='search' className='form-control form-control-lg' value={rascunho}
            onChange={(ev) => setRascunho(ev.target.value)} placeholder={t('catalogo.pesquisar_exemplo')}
            maxLength={300} />
          <button type='submit' className='btn btn-dark d-flex align-items-center gap-2'>
            <Search size={18} aria-hidden='true' />
            <span className='d-none d-sm-inline'>{t('catalogo.pesquisar')}</span>
            <span className='visually-hidden d-sm-none'>{t('catalogo.pesquisar')}</span>
          </button>
        </div>
      </form>

      <div className='d-flex flex-wrap align-items-center gap-3 mb-4 small' aria-label={t('catalogo.filtros')} role='group'>
        <div className='d-flex align-items-center gap-2'>
          <label htmlFor='categoria' className='text-secondary'>{t('catalogo.categoria')}</label>
          <select id='categoria' className='form-select form-select-sm w-auto' value={categoria}
            onChange={(ev) => alterar({ categoria: ev.target.value })}>
            <option value=''>{t('catalogo.todas')}</option>
            {categorias.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>
        </div>
        <div className='form-check mb-0'>
          <input id='disponivel' type='checkbox' className='form-check-input' checked={soDisponiveis}
            onChange={(ev) => alterar({ disponivel: ev.target.checked ? '1' : '' })} />
          <label htmlFor='disponivel' className='form-check-label'>{t('catalogo.so_livres')}</label>
        </div>
      </div>

      <section aria-label={t('catalogo.resultados')} aria-busy={estado === null}>
        {estado?.fase === 'erro' && <Alert variant='danger'>{estado.mensagem}</Alert>}
        {estado?.fase === 'pronto' && estado.total === 0 && (
          <Alert title={t('catalogo.sem_resultados')}>{t('catalogo.sem_resultados_dica')}</Alert>
        )}
        {estado?.fase === 'pronto' && estado.total > 0 && (
          <>
            <p className='text-secondary' role='status' data-testid='total-resultados'>
              {t(estado.total === 1 ? 'catalogo.total_um' : 'catalogo.total', { total: String(estado.total) })}
            </p>
            <ul className='list-unstyled d-flex flex-column gap-3'>
              {estado.resultado.map((obra) => (
                <li key={obra.idObra} className='d-flex gap-3 align-items-start' data-testid='resultado'>
                  <CapaObra capa={obra.capa} tipo={obra.tipo} largura={56} />
                  <div className='min-w-0'>
                    <Link to={`/catalogo/${obra.idObra}`} state={{ pesquisa: url.pedido }}
                      className='fw-semibold text-break'>
                      {obra.nomeObra}
                    </Link>
                    {obra.tipo === 'REVISTA' && <span className='ms-2 small'>{descrever(obra)}</span>}
                    <div className='small text-secondary text-break'>{obra.autor} · {obra.anoPublicacao}</div>
                    <Disponibilidade livre={obra.existemExemplaresLivres} />
                  </div>
                </li>
              ))}
            </ul>
            {estado.paginas > 1 && (
              <nav className='d-flex align-items-center gap-3' aria-label={t('catalogo.paginas')}>
                <button type='button' className='btn btn-outline-dark btn-sm' disabled={estado.pagina === 0}
                  onClick={() => alterar({ pagina: String(estado.pagina) })}>
                  {t('catalogo.anterior')}
                </button>
                <span className='small'>
                  {t('catalogo.pagina_de', { pagina: String(estado.pagina + 1), paginas: String(estado.paginas) })}
                </span>
                <button type='button' className='btn btn-outline-dark btn-sm'
                  disabled={estado.pagina + 1 >= estado.paginas}
                  onClick={() => alterar({ pagina: String(estado.pagina + 2) })}>
                  {t('catalogo.seguinte')}
                </button>
              </nav>
            )}
          </>
        )}
      </section>
    </>
  );
};
