-- Obras, exemplares, empréstimos e reservas para experimentar os casos de utilização do UC01 ao UC09.
-- Numa base de dados nova, os exemplares ficam com os identificadores 1 a 10:
--   1, 2  Os Maias                  disponíveis
--   3     Memorial do Convento      emprestado à Rita, com o prazo ultrapassado; a Lia reservou a obra
--   4     A Cidade e as Serras      reservado para a Rita, à espera de levantamento
--   5-9   Livro do Desassossego     emprestados à Lia, que fica no limite de 5 empréstimos
--   10    Livro do Desassossego     disponível
-- Seguem-se obras para a pesquisa (UC05) e para o UC04: Mensagem (poesia), Ensaio sobre a Cegueira (sem
-- exemplares livres), um livro de informática e dois números da revista Ciência & Futuro (ISSN 2182-1356).
-- Corre depois de R__contas.sql (ordem alfabética) e não repete nada que já exista.

do $$
declare
    rita bigint := (select id from requisitante where numero_leitor = 'L000001');
    lia  bigint := (select id from requisitante where numero_leitor = 'L000003');
    obra bigint;
    exemplar bigint;
begin
    -- As primeiras versões deste ficheiro tinham ISBN com o dígito de controlo errado.
    update livro set isbn = '9789720049575' where isbn = '9789720049571';
    update livro set isbn = '9789722124768' where isbn = '9789722124764';
    update livro set isbn = '9789720049582' where isbn = '9789720049588';
    update livro set isbn = '9789723716405' where isbn = '9789723716401';

    if not exists (select 1 from livro where isbn = '9789720049575') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Os Maias', 'Eça de Queirós', 'Porto Editora', 2016, 'Romance') returning id into obra;
        insert into livro (id, isbn, edicao) values (obra, '9789720049575', '1.ª');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'A-01', 'DISPONIVEL', 'BOM_ESTADO'),
               (obra, 'A-01', 'DISPONIVEL', 'BOM_ESTADO');
    end if;

    if not exists (select 1 from livro where isbn = '9789722124768') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Memorial do Convento', 'José Saramago', 'Porto Editora', 2020, 'Romance') returning id into obra;
        insert into livro (id, isbn) values (obra, '9789722124768');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'A-02', 'EMPRESTADO', 'BOM_ESTADO') returning id into exemplar;
        insert into emprestimo (exemplar_id, requisitante_id, data_emprestimo, data_limite_devolucao, estado)
        values (exemplar, rita, current_date - 20, current_date - 5, 'ATIVO');
        insert into reserva (obra_id, requisitante_id, data_reserva, estado)
        values (obra, lia, localtimestamp - interval '3 days', 'PENDENTE');
    end if;

    if not exists (select 1 from livro where isbn = '9789720049582') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('A Cidade e as Serras', 'Eça de Queirós', 'Porto Editora', 2017, 'Romance') returning id into obra;
        insert into livro (id, isbn) values (obra, '9789720049582');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'A-03', 'RESERVADO', 'BOM_ESTADO') returning id into exemplar;
        insert into reserva (obra_id, requisitante_id, exemplar_id, data_reserva, data_limite_levantamento, estado)
        values (obra, rita, exemplar, localtimestamp - interval '5 days', localtimestamp + interval '2 days',
                'AGUARDANDO_LEVANTAMENTO');
    end if;

    if not exists (select 1 from livro where isbn = '9789723716405') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Livro do Desassossego', 'Fernando Pessoa', 'Assírio & Alvim', 2014, 'Prosa') returning id into obra;
        insert into livro (id, isbn) values (obra, '9789723716405');
        for i in 1..5 loop
            insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
            values (obra, 'B-01', 'EMPRESTADO', 'BOM_ESTADO') returning id into exemplar;
            insert into emprestimo (exemplar_id, requisitante_id, data_emprestimo, data_limite_devolucao, estado)
            values (exemplar, lia, current_date - 2, current_date + 13, 'ATIVO');
        end loop;
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'B-01', 'DISPONIVEL', 'BOM_ESTADO');
    end if;
    if not exists (select 1 from livro where isbn = '9789722361453') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Mensagem', 'Fernando Pessoa', 'Assírio & Alvim', 2019, 'Poesia') returning id into obra;
        insert into livro (id, isbn) values (obra, '9789722361453');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'C-01', 'DISPONIVEL', 'BOM_ESTADO'),
               (obra, 'C-01', 'DISPONIVEL', 'BOM_ESTADO');
    end if;

    if not exists (select 1 from livro where isbn = '9789896601232') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Ensaio sobre a Cegueira', 'José Saramago', 'Porto Editora', 2021, 'Romance') returning id into obra;
        insert into livro (id, isbn) values (obra, '9789896601232');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'A-04', 'EM_MANUTENCAO', 'DANIFICADO');
    end if;

    if not exists (select 1 from livro where isbn = '9789895620715') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Introdução à Programação em Kotlin', 'Ana Ribeiro', 'FCA', 2025, 'Informática') returning id into obra;
        insert into livro (id, isbn, edicao) values (obra, '9789895620715', '2.ª');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'D-01', 'DISPONIVEL', 'BOM_ESTADO');
    end if;

    for n in 1..2 loop
        if not exists (select 1 from revista where issn = '21821356' and volume = 3 and numero = n) then
            insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
            values ('Ciência & Futuro', 'Vários', 'Ciência Viva', 2026, 'Ciência') returning id into obra;
            insert into revista (id, issn, volume, numero) values (obra, '21821356', 3, n);
            insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
            values (obra, 'R-01', 'DISPONIVEL', 'BOM_ESTADO');
        end if;
    end loop;
    -- UC08: o histórico da Rita, um devolvido a tempo e outro com atraso. A Lia não tem histórico (4a).
    if not exists (select 1 from emprestimo where requisitante_id = rita and estado = 'CONCLUIDO') then
        insert into emprestimo (exemplar_id, requisitante_id, data_emprestimo, data_limite_devolucao,
                                estado, data_devolucao_efetiva)
        select e.id, rita, current_date - 70, current_date - 55, 'CONCLUIDO', localtimestamp - interval '58 days'
        from exemplar e join livro l on l.id = e.obra_id where l.isbn = '9789720049575' order by e.id limit 1;
        insert into emprestimo (exemplar_id, requisitante_id, data_emprestimo, data_limite_devolucao,
                                estado, data_devolucao_efetiva)
        select e.id, rita, current_date - 40, current_date - 25, 'CONCLUIDO', localtimestamp - interval '21 days'
        from exemplar e join livro l on l.id = e.obra_id where l.isbn = '9789722361453' order by e.id limit 1;
    end if;
end $$;
