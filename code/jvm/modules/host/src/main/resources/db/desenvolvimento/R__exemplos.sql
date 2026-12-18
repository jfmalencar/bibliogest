-- Obras, exemplares, empréstimos e reservas para experimentar o UC01, o UC02 e o UC06.
-- Numa base de dados nova, os exemplares ficam com os identificadores 1 a 10:
--   1, 2  Os Maias                  disponíveis
--   3     Memorial do Convento      emprestado à Rita, com o prazo ultrapassado; a Lia reservou a obra
--   4     A Cidade e as Serras      reservado para a Rita, à espera de levantamento
--   5-9   Livro do Desassossego     emprestados à Lia, que fica no limite de 5 empréstimos
--   10    Livro do Desassossego     disponível
-- Corre depois de R__contas.sql (ordem alfabética) e não repete nada que já exista.

do $$
declare
    rita bigint := (select id from requisitante where numero_leitor = 'L000001');
    lia  bigint := (select id from requisitante where numero_leitor = 'L000003');
    obra bigint;
    exemplar bigint;
begin
    if not exists (select 1 from livro where isbn = '9789720049571') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Os Maias', 'Eça de Queirós', 'Porto Editora', 2016, 'Romance') returning id into obra;
        insert into livro (id, isbn, edicao) values (obra, '9789720049571', '1.ª');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'A-01', 'DISPONIVEL', 'BOM_ESTADO'),
               (obra, 'A-01', 'DISPONIVEL', 'BOM_ESTADO');
    end if;

    if not exists (select 1 from livro where isbn = '9789722124764') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Memorial do Convento', 'José Saramago', 'Porto Editora', 2020, 'Romance') returning id into obra;
        insert into livro (id, isbn) values (obra, '9789722124764');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'A-02', 'EMPRESTADO', 'BOM_ESTADO') returning id into exemplar;
        insert into emprestimo (exemplar_id, requisitante_id, data_emprestimo, data_limite_devolucao, estado)
        values (exemplar, rita, current_date - 20, current_date - 5, 'ATIVO');
        insert into reserva (obra_id, requisitante_id, data_reserva, estado)
        values (obra, lia, localtimestamp - interval '3 days', 'PENDENTE');
    end if;

    if not exists (select 1 from livro where isbn = '9789720049588') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('A Cidade e as Serras', 'Eça de Queirós', 'Porto Editora', 2017, 'Romance') returning id into obra;
        insert into livro (id, isbn) values (obra, '9789720049588');
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'A-03', 'RESERVADO', 'BOM_ESTADO') returning id into exemplar;
        insert into reserva (obra_id, requisitante_id, exemplar_id, data_reserva, data_limite_levantamento, estado)
        values (obra, rita, exemplar, localtimestamp - interval '5 days', localtimestamp + interval '2 days',
                'AGUARDANDO_LEVANTAMENTO');
    end if;

    if not exists (select 1 from livro where isbn = '9789723716401') then
        insert into obra_bibliografica (nome_obra, autor, editora, ano_publicacao, categoria)
        values ('Livro do Desassossego', 'Fernando Pessoa', 'Assírio & Alvim', 2014, 'Prosa') returning id into obra;
        insert into livro (id, isbn) values (obra, '9789723716401');
        for i in 1..5 loop
            insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
            values (obra, 'B-01', 'EMPRESTADO', 'BOM_ESTADO') returning id into exemplar;
            insert into emprestimo (exemplar_id, requisitante_id, data_emprestimo, data_limite_devolucao, estado)
            values (exemplar, lia, current_date - 2, current_date + 13, 'ATIVO');
        end loop;
        insert into exemplar (obra_id, localizacao_estante, estado_operacional, estado_conservacao)
        values (obra, 'B-01', 'DISPONIVEL', 'BOM_ESTADO');
    end if;
end $$;
