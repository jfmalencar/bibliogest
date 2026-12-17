-- Cria uma conta de Bibliotecário ou de Gestor. As de Requisitante são criadas pelo próprio leitor (UC11).
-- Em code/deploy:
--   docker compose cp criar-conta.sql postgres:/tmp/criar-conta.sql
--   docker compose exec postgres psql -U bibliogest -f /tmp/criar-conta.sql

\set ON_ERROR_STOP on
\set QUIET on

\prompt 'Perfil (bibliotecario ou gestor): ' perfil
\prompt 'Nome: ' nome
\prompt 'Nome de utilizador: ' nome_utilizador
\prompt 'Email: ' email
\prompt 'Palavra-passe (fica visível no ecrã): ' palavra_passe
\prompt 'Número de funcionário (bibliotecario) ou cargo (gestor): ' detalhe

select :'perfil' = 'bibliotecario' as e_bibliotecario,
       :'perfil' = 'gestor' as e_gestor,
       length(:'palavra_passe') >= 8 as palavra_passe_valida \gset

\if :palavra_passe_valida
\else
    \echo 'A palavra-passe tem de ter pelo menos 8 caracteres. Nenhuma conta foi criada.'
    \quit
\endif

begin;
create extension if not exists pgcrypto;

\if :e_bibliotecario
    with novo as (
        insert into utilizador (nome, nome_utilizador, email, palavra_passe_hash)
        values (:'nome', :'nome_utilizador', :'email', crypt(:'palavra_passe', gen_salt('bf', 10)))
        returning id
    )
    insert into bibliotecario (id, numero_funcionario) select id, :'detalhe' from novo;
    commit;
    \echo 'Conta criada.'
\elif :e_gestor
    with novo as (
        insert into utilizador (nome, nome_utilizador, email, palavra_passe_hash)
        values (:'nome', :'nome_utilizador', :'email', crypt(:'palavra_passe', gen_salt('bf', 10)))
        returning id
    )
    insert into gestor (id, cargo) select id, :'detalhe' from novo;
    commit;
    \echo 'Conta criada.'
\else
    rollback;
    \echo 'Perfil desconhecido. Nenhuma conta foi criada.'
\endif
