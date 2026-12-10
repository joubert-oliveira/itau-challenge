# 0010 — Pacotes por camada, depois por funcionalidade

- Status: Aceita
- Data: 2026-12-10

## Contexto
A ADR 0001 define as quatro camadas, mas não como organizar as classes de
cada recurso (Department, Position, Employee) dentro delas. O padrão vira
skill, então precisa ser previsível.

## Decisão
Camada primeiro, funcionalidade depois, sob `com.example.people`:

| Pacote | Contém |
|---|---|
| `domain.<recurso>` | entidade, value objects, serviço de domínio, port de repositório, fábrica de erros |
| `domain.shared` | exceções base e regras de texto comuns |
| `application.<recurso>` | casos de uso (`*UseCase`), comandos (`*Command`) e resultados (`*Result`) |
| `infrastructure.persistence.<recurso>` | `*JpaEntity`, `*JpaRepository`, `*RepositoryAdapter` |
| `infrastructure.config` | configuração do Spring (ex.: `Clock`) |
| `interfaces.rest.<recurso>` | `*Controller`, `*Request`, `*Response` |
| `interfaces.rest.error` | tratador de erros (ADR 0009) |

## Alternativas consideradas
- Funcionalidade primeiro (`department.domain`, ...): agrupa tudo do
  recurso, mas exige reescrever as regras do ArchUnit e espalha a fronteira
  das camadas por vários pacotes.

## Consequências
- As regras do ArchUnit continuam valendo sem mudança.
- Os arquivos de um recurso ficam em quatro pacotes; a skill `new-use-case`
  lista onde cada um vai.
