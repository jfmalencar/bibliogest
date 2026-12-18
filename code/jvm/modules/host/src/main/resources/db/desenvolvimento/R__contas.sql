-- Contas para desenvolvimento e testes. A palavra-passe de todas é "biblioteca".
-- O Flyway volta a correr este ficheiro sempre que ele muda, por isso tem de poder repetir-se.

insert into utilizador (nome, nome_utilizador, email, palavra_passe_hash)
values ('Rita Requisitante', 'requisitante', 'requisitante@exemplo.pt', '$2b$10$ZvGysJB01zKeDj8/V06UWu6JWyJt1lb6gyU1/IaJzF5oW9cxCqT7i'),
       ('Simão Suspenso', 'suspenso', 'suspenso@exemplo.pt', '$2b$10$WFR46FSqcJYBZR8hnvivGe3.OMybjYekt78mhoWbMWsulpYkKyj.C'),
       ('Bento Bibliotecário', 'bibliotecario', 'bibliotecario@exemplo.pt', '$2b$10$vlwo4XmKaxQP6bW7qVGt3.A5.ZlqADyhn0kX3Fx5l6ZdkzdCLGj6m'),
       ('Glória Gestora', 'gestor', 'gestor@exemplo.pt', '$2b$10$rp1tfMm.gTC7ArGhv5yJie2F1BtVzdCdvwN94jbcRKWXn/CoV4dua'),
       ('Lia Limite', 'limite', 'limite@exemplo.pt', '$2b$10$NIigtLpALQWiG5rCj6VtYecTya0j3WP6SJQsfk1xypGftj/VNT1mW')
on conflict do nothing;

insert into requisitante (id, numero_leitor, estado_conta)
select id, 'L000001', 'ATIVA' from utilizador where nome_utilizador = 'requisitante'
union all
select id, 'L000002', 'SUSPENSA' from utilizador where nome_utilizador = 'suspenso'
union all
select id, 'L000003', 'ATIVA' from utilizador where nome_utilizador = 'limite'
on conflict do nothing;

insert into bibliotecario (id, numero_funcionario)
select id, 'F000001' from utilizador where nome_utilizador = 'bibliotecario'
on conflict do nothing;

insert into gestor (id, cargo)
select id, 'Direção' from utilizador where nome_utilizador = 'gestor'
on conflict do nothing;

-- A sequência dos números de leitor continua depois das contas de exemplo (UC11).
select setval('numero_leitor_seq',
              greatest(1, (select max(substring(numero_leitor from 2)::bigint)
                           from requisitante where numero_leitor ~ '^L[0-9]{6}$')),
              true);
