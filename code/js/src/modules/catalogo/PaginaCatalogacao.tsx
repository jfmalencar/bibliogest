import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Plus, Trash2 } from 'lucide-react';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { servicoCatalogo } from '@/shared/services/catalogo';
import type { DTONovaObra, DTOObra, DTOVerificacaoCodigo, TipoObra } from '@/shared/services/catalogo/catalogo.types';
import { formatarCodigo } from '@/shared/utils/codigos';
import { mensagemErro } from '@/shared/utils/erros';

import { useDescricaoEdicao } from './useDescricaoEdicao';

type Fase =
  | { passo: 'codigo' }
  | { passo: 'existente'; verificacao: DTOVerificacaoCodigo }
  | { passo: 'nova'; tipo: TipoObra; codigo: string; base?: DTOObra }
  | { passo: 'exemplares'; obra: DTOObra }
  | { passo: 'concluido'; obra: DTOObra; novos: number[] };

/**
 * UC04 -- Catalogar Obra Bibliográfica (VistaCatalogacao). Primeiro o código (passos 2 a 4), depois os
 * dados da obra nova (passos 5 e 6) ou, se já existir, só os exemplares a acrescentar (cenários 4a e 4b).
 */
export const PaginaCatalogacao = () => {
  const { t } = useI18n();
  const [fase, setFase] = useState<Fase>({ passo: 'codigo' });
  const recomecar = () => setFase({ passo: 'codigo' });

  return (
    <div style={{ maxWidth: 720 }}>
      <h1 className='mb-4'>{t('catalogacao.titulo')}</h1>

      {fase.passo === 'codigo' && (
        <FormCodigo
          onVerificado={(v) => setFase(v.obras.length === 0
            ? { passo: 'nova', tipo: v.tipo, codigo: v.codigo }
            : { passo: 'existente', verificacao: v })}
        />
      )}

      {fase.passo === 'existente' && (
        <ObrasExistentes
          verificacao={fase.verificacao}
          onAcrescentar={(obra) => setFase({ passo: 'exemplares', obra })}
          onNovoNumero={() => setFase({
            passo: 'nova', tipo: 'REVISTA', codigo: fase.verificacao.codigo, base: fase.verificacao.obras.at(-1),
          })}
          onCancelar={recomecar}
        />
      )}

      {fase.passo === 'nova' && (
        <FormNovaObra tipo={fase.tipo} codigo={fase.codigo} base={fase.base} onCancelar={recomecar}
          onCatalogada={(obra) => setFase({ passo: 'concluido', obra, novos: obra.exemplares.map((e) => e.idExemplar) })} />
      )}

      {fase.passo === 'exemplares' && (
        <FormExemplares obra={fase.obra} onCancelar={recomecar}
          onAcrescentados={(obra) => {
            const antigos = new Set(fase.obra.exemplares.map((e) => e.idExemplar));
            setFase({ passo: 'concluido', obra, novos: obra.exemplares.map((e) => e.idExemplar).filter((id) => !antigos.has(id)) });
          }} />
      )}

      {fase.passo === 'concluido' && <Confirmacao obra={fase.obra} novos={fase.novos} onOutra={recomecar} />}
    </div>
  );
};

// ------------------------------------------------------------------ Passos 2 a 4

const FormCodigo = ({ onVerificado }: { onVerificado: (v: DTOVerificacaoCodigo) => void }) => {
  const { t } = useI18n();
  const [tipo, setTipo] = useState<TipoObra>('LIVRO');
  const [codigo, setCodigo] = useState('');
  const [erro, setErro] = useState<string | null>(null);
  const [aEnviar, setAEnviar] = useState(false);
  const campo = useRef<HTMLInputElement>(null);

  const verificar = async (ev: FormEvent) => {
    ev.preventDefault();
    setErro(null);
    setAEnviar(true);
    const r = await servicoCatalogo.verificarCodigo(tipo, codigo);
    setAEnviar(false);
    if (r.success) return onVerificado(r.data);
    setErro(mensagemErro(t, r.erro.codigo === 'CODIGO_INVALIDO' ? `CODIGO_INVALIDO_${tipo}` : r.erro.codigo));
    campo.current?.select();
  };

  return (
    <form onSubmit={verificar} className='d-flex flex-column gap-3'>
      <fieldset>
        <legend className='form-label fs-6'>{t('catalogacao.tipo')}</legend>
        {(['LIVRO', 'REVISTA'] as const).map((opcao) => (
          <div key={opcao} className='form-check form-check-inline'>
            <input id={`tipo-${opcao}`} type='radio' name='tipo' className='form-check-input' checked={tipo === opcao}
              onChange={() => setTipo(opcao)} />
            <label htmlFor={`tipo-${opcao}`} className='form-check-label'>
              {t(opcao === 'LIVRO' ? 'catalogo.livro' : 'catalogo.revista')}
            </label>
          </div>
        ))}
      </fieldset>
      <div>
        <label htmlFor='codigo' className='form-label'>{tipo === 'LIVRO' ? 'ISBN' : 'ISSN'}</label>
        <div className='d-flex gap-2'>
          <input ref={campo} id='codigo' className='form-control' value={codigo} autoFocus required autoComplete='off'
            maxLength={20} onChange={(ev) => setCodigo(ev.target.value)} aria-describedby='ajudaCodigo' />
          <button type='submit' className='btn btn-dark' disabled={aEnviar}>{t('catalogacao.verificar')}</button>
        </div>
        <div id='ajudaCodigo' className='form-text'>{t('catalogacao.ajuda_codigo')}</div>
      </div>
      {erro && <Alert variant='danger'>{erro}</Alert>}
    </form>
  );
};

// ------------------------------------------------------------------ Cenários 4a e 4b

type PropsExistentes = {
  verificacao: DTOVerificacaoCodigo;
  onAcrescentar: (obra: DTOObra) => void;
  onNovoNumero: () => void;
  onCancelar: () => void;
};

const ObrasExistentes = ({ verificacao, onAcrescentar, onNovoNumero, onCancelar }: PropsExistentes) => {
  const { t } = useI18n();
  const descrever = useDescricaoEdicao();
  const revista = verificacao.tipo === 'REVISTA';
  const codigo = formatarCodigo(verificacao.tipo, verificacao.codigo);

  return (
    <div className='d-flex flex-column gap-3'>
      <Alert variant='warning' title={t(revista ? 'catalogacao.revista_existe' : 'catalogacao.livro_existe', { codigo })}>
        {t(revista ? 'catalogacao.revista_existe_dica' : 'catalogacao.livro_existe_dica')}
      </Alert>
      <ul className='list-group'>
        {verificacao.obras.map((obra) => (
          <li key={obra.idObra} className='list-group-item d-flex flex-wrap gap-2 align-items-center' data-testid='obra-existente'>
            <div className='me-auto min-w-0'>
              <div className='fw-semibold text-break'>{obra.nomeObra} {revista && <span className='fw-normal'>· {descrever(obra)}</span>}</div>
              <div className='small text-secondary'>
                {obra.autor} · {t(obra.exemplares.length === 1 ? 'catalogacao.exemplares_um' : 'catalogacao.exemplares',
                  { total: String(obra.exemplares.length) })}
              </div>
            </div>
            <button type='button' className='btn btn-outline-dark btn-sm' onClick={() => onAcrescentar(obra)}>
              {t('catalogacao.acrescentar_exemplares')}
            </button>
          </li>
        ))}
      </ul>
      <div className='d-flex flex-wrap gap-2'>
        {revista && <button type='button' className='btn btn-dark' onClick={onNovoNumero}>{t('catalogacao.novo_numero')}</button>}
        <button type='button' className='btn btn-link' onClick={onCancelar}>{t('catalogacao.outro_codigo')}</button>
      </div>
    </div>
  );
};

// ------------------------------------------------------------------ Passo 6: exemplares

/** Uma linha por exemplar, com a localização na estante. Um exemplar novo copia a localização do anterior. */
const ListaLocalizacoes = ({ valores, onChange }: { valores: string[]; onChange: (v: string[]) => void }) => {
  const { t } = useI18n();
  const ultimo = useRef<HTMLInputElement>(null);
  const focarUltimo = useRef(false);

  useEffect(() => {
    if (focarUltimo.current) ultimo.current?.select();
    focarUltimo.current = false;
  }, [valores.length]);

  return (
    <fieldset>
      <legend className='fs-5'>{t('catalogacao.exemplares_titulo')}</legend>
      <p className='form-text mt-0'>{t('catalogacao.exemplares_dica')}</p>
      <ol className='list-unstyled d-flex flex-column gap-2'>
        {valores.map((valor, i) => (
          <li key={i} className='d-flex gap-2 align-items-center'>
            <label htmlFor={`localizacao-${i}`} className='text-nowrap small' style={{ minWidth: '6.5rem' }}>
              {t('catalogacao.exemplar_n', { n: String(i + 1) })}
            </label>
            <input id={`localizacao-${i}`} ref={i === valores.length - 1 ? ultimo : undefined} className='form-control'
              value={valor} required maxLength={100} placeholder={t('catalogacao.localizacao_exemplo')}
              onChange={(ev) => onChange(valores.map((v, j) => (j === i ? ev.target.value : v)))} />
            <button type='button' className='btn btn-outline-secondary' disabled={valores.length === 1}
              aria-label={t('catalogacao.remover_exemplar', { n: String(i + 1) })}
              onClick={() => onChange(valores.filter((_, j) => j !== i))}>
              <Trash2 size={16} aria-hidden='true' />
            </button>
          </li>
        ))}
      </ol>
      <button type='button' className='btn btn-outline-dark btn-sm d-inline-flex align-items-center gap-1'
        disabled={valores.length >= 50}
        onClick={() => { focarUltimo.current = true; onChange([...valores, valores.at(-1) ?? '']); }}>
        <Plus size={16} aria-hidden='true' />{t('catalogacao.mais_exemplar')}
      </button>
    </fieldset>
  );
};

type PropsExemplares = { obra: DTOObra; onAcrescentados: (obra: DTOObra) => void; onCancelar: () => void };

const FormExemplares = ({ obra, onAcrescentados, onCancelar }: PropsExemplares) => {
  const { t } = useI18n();
  const descrever = useDescricaoEdicao();
  const [localizacoes, setLocalizacoes] = useState([obra.exemplares.at(-1)?.localizacaoEstante ?? '']);
  const [erro, setErro] = useState<string | null>(null);
  const [aEnviar, setAEnviar] = useState(false);

  const enviar = async (ev: FormEvent) => {
    ev.preventDefault();
    setErro(null);
    setAEnviar(true);
    const r = await servicoCatalogo.adicionarExemplares(obra.idObra, localizacoes);
    setAEnviar(false);
    if (r.success) onAcrescentados(r.data);
    else setErro(mensagemErro(t, r.erro.codigo));
  };

  return (
    <form onSubmit={enviar} className='d-flex flex-column gap-3'>
      <p className='mb-0'>
        <span className='fw-semibold'>{obra.nomeObra}</span> {descrever(obra) && <>· {descrever(obra)}</>}
      </p>
      <ListaLocalizacoes valores={localizacoes} onChange={setLocalizacoes} />
      {erro && <Alert variant='danger'>{erro}</Alert>}
      <div className='d-flex gap-2'>
        <button type='submit' className='btn btn-dark' disabled={aEnviar}>{t('catalogacao.registar_exemplares')}</button>
        <button type='button' className='btn btn-link' onClick={onCancelar}>{t('catalogacao.cancelar')}</button>
      </div>
    </form>
  );
};

// ------------------------------------------------------------------ Passos 5 a 7: obra nova

type PropsNova = {
  tipo: TipoObra;
  codigo: string;
  base?: DTOObra;
  onCatalogada: (obra: DTOObra) => void;
  onCancelar: () => void;
};

const FormNovaObra = ({ tipo, codigo, base, onCatalogada, onCancelar }: PropsNova) => {
  const { t } = useI18n();
  const anoMaximo = new Date().getFullYear() + 1;
  const [dados, setDados] = useState({
    nomeObra: base?.nomeObra ?? '',
    autor: base?.autor ?? '',
    editora: base?.editora ?? '',
    anoPublicacao: base ? String(base.anoPublicacao) : '',
    categoria: base?.categoria ?? '',
    capa: '',
    edicao: '',
    volume: base?.volume ? String(base.volume) : '',
    numero: '',
  });
  const [localizacoes, setLocalizacoes] = useState(['']);
  const [categorias, setCategorias] = useState<string[]>([]);
  const [erro, setErro] = useState<string | null>(null);
  const [aEnviar, setAEnviar] = useState(false);

  useEffect(() => {
    servicoCatalogo.categorias().then((r) => r.success && setCategorias(r.data));
  }, []);

  const campo = (nome: keyof typeof dados) => ({
    id: nome,
    value: dados[nome],
    onChange: (ev: { target: { value: string } }) => setDados({ ...dados, [nome]: ev.target.value }),
  });

  const enviar = async (ev: FormEvent) => {
    ev.preventDefault();
    setErro(null);
    const pedido: DTONovaObra = {
      tipo,
      codigo,
      nomeObra: dados.nomeObra,
      autor: dados.autor,
      editora: dados.editora,
      anoPublicacao: Number(dados.anoPublicacao),
      categoria: dados.categoria,
      capa: dados.capa.trim() || null,
      edicao: tipo === 'LIVRO' ? dados.edicao.trim() || null : null,
      volume: tipo === 'REVISTA' ? Number(dados.volume) : null,
      numero: tipo === 'REVISTA' ? Number(dados.numero) : null,
      exemplares: localizacoes,
    };
    setAEnviar(true);
    const r = await servicoCatalogo.catalogarObra(pedido);
    setAEnviar(false);
    if (r.success) onCatalogada(r.data);
    else setErro(mensagemErro(t, r.erro.codigo));
  };

  return (
    <form onSubmit={enviar} className='d-flex flex-column gap-3'>
      <p className='mb-0'>
        {t(tipo === 'LIVRO' ? 'catalogacao.novo_livro' : 'catalogacao.nova_revista',
          { codigo: formatarCodigo(tipo, codigo) })}
      </p>
      <div>
        <label htmlFor='nomeObra' className='form-label'>{t('catalogacao.nome_obra')}</label>
        <input {...campo('nomeObra')} className='form-control' required maxLength={500} autoFocus />
      </div>
      <div className='row g-3'>
        <div className='col-sm-6'>
          <label htmlFor='autor' className='form-label'>{t('catalogo.autor')}</label>
          <input {...campo('autor')} className='form-control' required maxLength={300} />
        </div>
        <div className='col-sm-6'>
          <label htmlFor='editora' className='form-label'>{t('catalogo.editora')}</label>
          <input {...campo('editora')} className='form-control' required maxLength={200} />
        </div>
        <div className='col-6 col-sm-3'>
          <label htmlFor='anoPublicacao' className='form-label'>{t('catalogo.ano')}</label>
          <input {...campo('anoPublicacao')} type='number' className='form-control' required min={1450} max={anoMaximo} />
        </div>
        <div className='col-6 col-sm-4'>
          <label htmlFor='categoria' className='form-label'>{t('catalogo.categoria')}</label>
          <input {...campo('categoria')} className='form-control' required maxLength={100} list='categorias' />
          <datalist id='categorias'>{categorias.map((c) => <option key={c} value={c} />)}</datalist>
        </div>
        {tipo === 'LIVRO'
          ? (
            <div className='col-sm-5'>
              <label htmlFor='edicao' className='form-label'>{t('catalogo.campo_edicao')} <span className='text-secondary'>({t('catalogacao.opcional')})</span></label>
              <input {...campo('edicao')} className='form-control' maxLength={50} placeholder={t('catalogacao.edicao_exemplo')} />
            </div>
          )
          : (
            <>
              <div className='col-6 col-sm-2'>
                <label htmlFor='volume' className='form-label'>{t('catalogacao.volume')}</label>
                <input {...campo('volume')} type='number' className='form-control' required min={1} max={99999} />
              </div>
              <div className='col-6 col-sm-3'>
                <label htmlFor='numero' className='form-label'>{t('catalogacao.numero')}</label>
                <input {...campo('numero')} type='number' className='form-control' required min={1} max={99999} />
              </div>
            </>
          )}
      </div>
      <div>
        <label htmlFor='capa' className='form-label'>{t('catalogacao.capa')} <span className='text-secondary'>({t('catalogacao.opcional')})</span></label>
        <input {...campo('capa')} type='url' className='form-control' maxLength={1000} placeholder='https://'
          aria-describedby='ajudaCapa' />
        <div id='ajudaCapa' className='form-text'>{t('catalogacao.capa_dica')}</div>
      </div>
      <ListaLocalizacoes valores={localizacoes} onChange={setLocalizacoes} />
      {erro && <Alert variant='danger'>{erro}</Alert>}
      <div className='d-flex gap-2'>
        <button type='submit' className='btn btn-dark' disabled={aEnviar}>{t('catalogacao.catalogar')}</button>
        <button type='button' className='btn btn-link' onClick={onCancelar}>{t('catalogacao.cancelar')}</button>
      </div>
    </form>
  );
};

// ------------------------------------------------------------------ Passo 8

const Confirmacao = ({ obra, novos, onOutra }: { obra: DTOObra; novos: number[]; onOutra: () => void }) => {
  const { t } = useI18n();
  const descrever = useDescricaoEdicao();
  const exemplares = obra.exemplares.filter((e) => novos.includes(e.idExemplar));

  return (
    <div className='d-flex flex-column gap-3'>
      <Alert variant='success' title={t('catalogacao.registado')}>
        {obra.nomeObra}{descrever(obra) && ` · ${descrever(obra)}`}
      </Alert>
      <section aria-labelledby='titulo-novos'>
        <h2 id='titulo-novos' className='fs-5'>{t('catalogacao.etiquetas')}</h2>
        <table className='table table-sm w-auto'>
          <thead>
            <tr><th scope='col'>{t('catalogacao.identificador')}</th><th scope='col'>{t('catalogacao.localizacao')}</th></tr>
          </thead>
          <tbody>
            {exemplares.map((e) => (
              <tr key={e.idExemplar} data-testid='exemplar-novo'>
                <td>{e.idExemplar}</td><td>{e.localizacaoEstante}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
      <div><button type='button' className='btn btn-dark' onClick={onOutra} autoFocus>{t('catalogacao.outra')}</button></div>
    </div>
  );
};
