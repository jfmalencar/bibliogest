import { Link, NavLink, Outlet } from 'react-router';

import { MenuSessao } from '@/shared/components/MenuSessao';
import { ScrollToTop } from '@/shared/components/ScrollToTop';
import { SeletorIdioma } from '@/shared/components/SeletorIdioma';
import { useI18n } from '@/shared/hooks/useI18n';
import { useSessao } from '@/shared/hooks/useSessao';

export const BackofficeLayout = () => {
  const { t } = useI18n();
  const { sessao } = useSessao();
  const balcao = sessao?.perfil === 'BIBLIOTECARIO';

  return (
    <div className='d-lg-flex'>
      <ScrollToTop />
      <aside className='menu-lateral text-white p-4 d-flex flex-column gap-4 flex-shrink-0'>
        <Link to='/backoffice' className='h4 mb-0 text-white text-decoration-none'>BiblioGest</Link>
        <nav className='d-flex flex-column gap-2' aria-label={t('menu.principal')}>
          <NavLink to='/backoffice' end className='text-white'>{t('menu.inicio')}</NavLink>
          {balcao && <NavLink to='/backoffice/emprestimos' className='text-white'>{t('menu.emprestimos')}</NavLink>}
          {balcao && <NavLink to='/backoffice/devolucoes' className='text-white'>{t('menu.devolucoes')}</NavLink>}
          {balcao && <NavLink to='/backoffice/catalogacao' className='text-white'>{t('menu.catalogacao')}</NavLink>}
          {balcao && <NavLink to='/backoffice/exemplares' className='text-white'>{t('menu.exemplares')}</NavLink>}
          {balcao && <NavLink to='/backoffice/codigos' className='text-white'>{t('menu.codigos')}</NavLink>}
          {sessao?.perfil === 'GESTOR' &&
            <NavLink to='/backoffice/relatorios' className='text-white'>{t('menu.relatorios')}</NavLink>}
        </nav>
        <div className='mt-lg-auto d-flex flex-column gap-3 align-items-start'>
          <MenuSessao />
          <SeletorIdioma />
          <Link to='/' className='small text-white'>{t('gestao.ver_site')}</Link>
        </div>
      </aside>
      <main className='flex-grow-1 p-4 p-lg-5'>
        <Outlet />
      </main>
    </div>
  );
};
