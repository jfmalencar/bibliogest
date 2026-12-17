# BiblioGest

Sistema web de gestão de biblioteca: catálogo público, empréstimos, devoluções, reservas com fila de espera e relatórios de utilização.

Projeto individual da unidade curricular de Engenharia de Software do Mestrado em Engenharia Informática e de Computadores (ISEL, 2026/27).

## Estado

A visão, os requisitos e a arquitetura estão documentados. A implementação ainda não começou: o primeiro objetivo é o mecanismo de Empréstimos (UC01, UC02 e UC06), com testes.

## Documentação

| Documento | Versão mais recente | Fonte |
| --- | --- | --- |
| Visão | [PDF](<docs/entregas/parte4/ES_MEIC_2026_27_-_Visão.pdf>) | [`docs/latex/visão`](<docs/latex/visão>) |
| Requisitos | [PDF](<docs/entregas/parte4/ES_MEIC_2026_27_-_Requisitos.pdf>) | [`docs/latex/requisitos`](docs/latex/requisitos) |
| Arquitetura | [PDF](<docs/entregas/parte4/ES_MEIC_2026_27_-_Arquitetura.pdf>) | [`docs/latex/arquitetura`](docs/latex/arquitetura) |

As versões entregues em cada iteração estão em [`docs/entregas`](docs/entregas).

## Casos de utilização principais

| ID | Caso de utilização | Ator |
| --- | --- | --- |
| UC01 | Emprestar Exemplar | Bibliotecário |
| UC02 | Devolver Exemplar | Bibliotecário |
| UC03 | Reservar Obra Bibliográfica | Requisitante |
| UC04 | Catalogar Obra Bibliográfica | Bibliotecário |
| UC05 | Consultar Catálogo Público | Utilizador |

O UC06 (Atribuir Exemplar a Reserva) é incluído pelo UC02, que entrega o exemplar devolvido à reserva mais antiga da fila. A lista completa, do UC01 ao UC13, está no documento de Requisitos.

## Arquitetura prevista

A solução tem três camadas (apresentação, domínio e acesso a dados) e seis subsistemas: Catálogo, Empréstimos, Reservas, Contas, Relatórios e Prazos.

- **Backend:** Kotlin e Spring Boot, com Spring Data JPA e Spring Security
- **Frontend:** TypeScript e React
- **Base de dados:** PostgreSQL
- **Implantação:** Docker Compose, com nginx, backend e base de dados

## Organização do repositório

```text
code/             código-fonte (por iniciar)
docs/entregas/    PDF entregues em cada iteração
docs/latex/       fontes LaTeX dos documentos
docs/uml/         diagramas em PlantUML
```

## Compilar os documentos

É preciso uma distribuição de LaTeX com `latexmk`. Por exemplo, para a Arquitetura:

```bash
cd docs/latex/arquitetura
latexmk -pdf main.tex
```

As imagens dos diagramas já estão em `figures/diagrams`. Se alterar um ficheiro `.puml`, gere a imagem com o [PlantUML](https://plantuml.com/download) e substitua a que está nessa pasta.

## Autor

Jessé Alencar

## Licença

[MIT](LICENSE)
