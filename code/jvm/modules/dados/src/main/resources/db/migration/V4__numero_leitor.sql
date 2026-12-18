-- UC11: números de leitor L000001, L000002, ... A sequência começa depois do maior número que já exista.
create sequence numero_leitor_seq;

select setval('numero_leitor_seq',
              greatest(1, coalesce((select max(substring(numero_leitor from 2)::bigint)
                                    from requisitante where numero_leitor ~ '^L[0-9]{6}$'), 0)),
              exists (select 1 from requisitante where numero_leitor ~ '^L[0-9]{6}$'));
