import { Link, NavLink, Outlet } from 'react-router';

import { ScrollToTop } from '@/shared/components/ScrollToTop';
import { SeletorIdioma } from '@/shared/components/SeletorIdioma';
import { useEstadoServico } from '@/shared/hooks/useEstadoServico';
import { useI18n } from '@/shared/hooks/useI18n';

export const PublicLayout = () => {
  const { t } = useI18n();
  const estado = useEstadoServico();

  return (
    <div className='d-flex flex-column min-vh-100'>
      <ScrollToTop />
      <header className='bg-marca text-white'>
        <div className='container d-flex flex-wrap align-items-center gap-3 py-3'>
          <Link to='/' className='h4 mb-0 text-white text-decoration-none me-auto'>BiblioGest</Link>
          <nav className='d-flex flex-wrap gap-3' aria-label={t('menu.principal')}>
            <NavLink to='/' end className='text-white'>{t('menu.inicio')}</NavLink>
            <NavLink to='/backoffice' className='text-white' data-testid='ligacao-gestao'>{t('menu.gestao')}</NavLink>
          </nav>
          <SeletorIdioma />
        </div>
      </header>
      <main className='container flex-grow-1 py-5'>
        <Outlet />
      </main>
      <footer className='bg-papel py-3'>
        <div className='container small text-secondary' role='status' data-testid='estado-servico'>
          {t(`estado.${estado}`)}
        </div>
      </footer>
    </div>
  );
};
