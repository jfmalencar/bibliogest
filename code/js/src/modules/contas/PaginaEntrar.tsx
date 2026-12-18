import { useRef, useState, type FormEvent } from 'react';
import { Link, Navigate, useLocation } from 'react-router';

import { Alert } from '@/shared/components/Alert';
import { useI18n } from '@/shared/hooks/useI18n';
import { useSessao } from '@/shared/hooks/useSessao';
import { paginaInicialDe } from '@/shared/utils/perfil';

export const PaginaEntrar = () => {
  const { sessao, iniciar } = useSessao();
  const { t } = useI18n();
  const estado = useLocation().state as { origem?: string; nomeUtilizador?: string } | null;
  const origem = estado?.origem;
  const campoPalavraPasse = useRef<HTMLInputElement>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [aEnviar, setAEnviar] = useState(false);

  if (sessao) return <Navigate to={origem ?? paginaInicialDe(sessao.perfil)} replace />;

  const submeter = async (ev: FormEvent<HTMLFormElement>) => {
    ev.preventDefault();
    const dados = new FormData(ev.currentTarget);
    setErro(null);
    setAEnviar(true);
    const resultado = await iniciar(String(dados.get('nomeUtilizador')), String(dados.get('palavraPasse')));
    setAEnviar(false);
    if (!resultado.success) {
      setErro(resultado.erro.codigo === 'CREDENCIAIS_INVALIDAS' ? 'sessao.credenciais_invalidas' : 'erro.desconhecido');
      campoPalavraPasse.current?.select();
    }
  };

  return (
    <form className='mx-auto' style={{ maxWidth: 380 }} onSubmit={submeter}>
      <h1 className='mb-4'>{t('sessao.titulo')}</h1>
      <div className='mb-3'>
        <label className='form-label' htmlFor='nomeUtilizador'>{t('sessao.nome_utilizador')}</label>
        <input
          className='form-control'
          id='nomeUtilizador'
          name='nomeUtilizador'
          autoComplete='username'
          autoCapitalize='none'
          defaultValue={estado?.nomeUtilizador}
          autoFocus={!estado?.nomeUtilizador}
          required
        />
      </div>
      <div className='mb-3'>
        <label className='form-label' htmlFor='palavraPasse'>{t('sessao.palavra_passe')}</label>
        <input
          ref={campoPalavraPasse}
          className='form-control'
          id='palavraPasse'
          name='palavraPasse'
          type='password'
          autoComplete='current-password'
          autoFocus={!!estado?.nomeUtilizador}
          required
        />
      </div>
      {erro && <div className='mb-3'><Alert variant='danger'>{t(erro)}</Alert></div>}
      <button type='submit' className='btn btn-dark w-100' disabled={aEnviar}>{t('sessao.entrar')}</button>
      <p className='mt-3 small'>{t('registo.sem_conta')} <Link to='/registar'>{t('registo.criar_conta')}</Link></p>
    </form>
  );
};
