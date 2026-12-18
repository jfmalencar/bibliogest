import { useRef, useState, type FormEvent } from 'react';
import { Link, Navigate } from 'react-router';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { useSessao } from '@/shared/hooks/useSessao';
import { servicoContas } from '@/shared/services/contas';
import type { CampoConta, DTOContaCriada, DTONovaConta } from '@/shared/services/contas/contas.types';
import { camposInvalidos, palavraPasseMaximo, palavraPasseMinimo } from '@/shared/utils/conta';
import { mensagemErro } from '@/shared/utils/erros';
import { paginaInicialDe } from '@/shared/utils/perfil';

const vazio: DTONovaConta = {
  nome: '', nomeUtilizador: '', email: '', palavraPasse: '', confirmacaoPalavraPasse: '', codigoAutorizacao: '',
};

type Campo = {
  nome: CampoConta;
  tipo?: string;
  autoComplete: string;
  maxLength: number;
};

const campos: Campo[] = [
  { nome: 'nome', autoComplete: 'name', maxLength: 200 },
  { nome: 'nomeUtilizador', autoComplete: 'username', maxLength: 50 },
  { nome: 'email', tipo: 'email', autoComplete: 'email', maxLength: 254 },
  { nome: 'palavraPasse', tipo: 'password', autoComplete: 'new-password', maxLength: palavraPasseMaximo },
  { nome: 'confirmacaoPalavraPasse', tipo: 'password', autoComplete: 'new-password', maxLength: palavraPasseMaximo },
  { nome: 'codigoAutorizacao', autoComplete: 'off', maxLength: 20 },
];

/**
 * UC11 -- Registar Conta. Os erros aparecem junto de cada campo (cenários 4a e 4b) e os dados escritos
 * mantêm-se; o primeiro campo a corrigir recebe o foco.
 */
export const PaginaRegistar = () => {
  const { t } = useI18n();
  const { sessao } = useSessao();
  const [dados, setDados] = useState(vazio);
  const [erros, setErros] = useState<Partial<Record<CampoConta, string>>>({});
  const [erroGeral, setErroGeral] = useState<string | null>(null);
  const [criada, setCriada] = useState<DTOContaCriada | null>(null);
  const [aEnviar, setAEnviar] = useState(false);
  const formulario = useRef<HTMLFormElement>(null);

  if (sessao && !criada) return <Navigate to={paginaInicialDe(sessao.perfil)} replace />;

  const focar = (campo: CampoConta) => formulario.current?.querySelector<HTMLInputElement>(`#${campo}`)?.focus();

  const mostrarErros = (novos: Partial<Record<CampoConta, string>>) => {
    setErros(novos);
    const primeiro = campos.find((c) => novos[c.nome]);
    if (primeiro) focar(primeiro.nome);
  };

  const submeter = async (ev: FormEvent) => {
    ev.preventDefault();
    setErroGeral(null);
    const invalidos = camposInvalidos(dados);
    if (invalidos.length > 0) {
      return mostrarErros(Object.fromEntries(invalidos.map((c) => [c, t(`registo.invalido.${c}`)])));
    }

    setAEnviar(true);
    const r = await servicoContas.registarConta(dados);
    setAEnviar(false);
    if (r.success) return setCriada(r.data);

    const camposErro = (r.erro.campos ?? []) as CampoConta[];
    if (r.erro.codigo === 'CREDENCIAIS_EM_USO') {
      return mostrarErros(Object.fromEntries(camposErro.map((c) => [c, t(`registo.em_uso.${c}`)])));
    }
    if (r.erro.codigo === 'CODIGO_NAO_ACEITE') {
      return mostrarErros({ codigoAutorizacao: t('erro.CODIGO_NAO_ACEITE') });
    }
    if (r.erro.codigo === 'DADOS_CONTA_INVALIDOS' && camposErro.length > 0) {
      return mostrarErros(Object.fromEntries(camposErro.map((c) => [c, t(`registo.invalido.${c}`)])));
    }
    setErros({});
    setErroGeral(mensagemErro(t, r.erro.codigo));
  };

  if (criada) {
    return (
      <div className='mx-auto' style={{ maxWidth: 480 }}>
        <h1 className='mb-4'>{t('registo.criada_titulo')}</h1>
        <Alert variant='success' title={t('registo.criada', { nome: criada.nome })}>
          {t('registo.numero_leitor')} <strong data-testid='numero-leitor'>{criada.numeroLeitor}</strong>
        </Alert>
        <p className='mt-3'>{t('registo.criada_dica')}</p>
        <Link to='/entrar' state={{ nomeUtilizador: criada.nomeUtilizador }} className='btn btn-dark'>
          {t('sessao.entrar')}
        </Link>
      </div>
    );
  }

  return (
    <form ref={formulario} className='mx-auto' style={{ maxWidth: 480 }} onSubmit={submeter} noValidate>
      <h1 className='mb-2'>{t('registo.titulo')}</h1>
      <p className='text-secondary mb-4'>{t('registo.introducao')}</p>
      {campos.map(({ nome, tipo, autoComplete, maxLength }) => {
        const ajuda = t(`registo.ajuda.${nome}`, { minimo: String(palavraPasseMinimo) });
        return (
        <div key={nome} className='mb-3'>
          <label className='form-label' htmlFor={nome}>{t(`registo.campo.${nome}`)}</label>
          <input
            id={nome}
            name={nome}
            type={tipo ?? 'text'}
            className={`form-control${erros[nome] ? ' is-invalid' : ''}`}
            value={dados[nome]}
            onChange={(ev) => setDados({ ...dados, [nome]: ev.target.value })}
            autoComplete={autoComplete}
            autoCapitalize={nome === 'nome' ? 'words' : 'none'}
            maxLength={maxLength}
            required
            aria-invalid={erros[nome] ? true : undefined}
            aria-describedby={[erros[nome] && `erro-${nome}`, ajuda && `ajuda-${nome}`].filter(Boolean).join(' ') || undefined}
          />
          {erros[nome] && <div id={`erro-${nome}`} className='invalid-feedback'>{erros[nome]}</div>}
          {ajuda && <div id={`ajuda-${nome}`} className='form-text'>{ajuda}</div>}
        </div>
        );
      })}
      {erroGeral && <div className='mb-3'><Alert variant='danger'>{erroGeral}</Alert></div>}
      <button type='submit' className='btn btn-dark w-100' disabled={aEnviar}>{t('registo.criar')}</button>
      <p className='mt-3 small'>{t('registo.ja_tem_conta')} <Link to='/entrar'>{t('sessao.entrar')}</Link></p>
    </form>
  );
};
