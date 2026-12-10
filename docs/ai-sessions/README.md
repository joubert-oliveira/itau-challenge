# Sessões com agentes

Sessões exportadas usadas como prova de uso do kit.

## Nome dos arquivos
`AAAA-MM-DD-NN-assunto.md` (ex.: `2026-12-10-01-department-sem-skill.md`).

## Antes de salvar aqui
- [ ] Sem dados pessoais reais, credenciais, tokens ou caminhos da máquina
- [ ] Sem nome da empresa avaliadora nem informações pessoais
- [ ] Trechos longos de saída de ferramenta resumidos

## Como os arquivos são gerados
Por um script local (fora do repositório), a partir do registro da sessão
do Claude Code (`.jsonl`) e de um intervalo de horário.

- **Entra:** as mensagens da pessoa, o texto das respostas do agente, as
  skills acionadas e a contagem das ferramentas usadas em cada passo.
- **Fica de fora:** o raciocínio interno, o conteúdo das chamadas e das
  saídas de ferramenta (código, diffs, logs) e os avisos do editor. O
  código está nos PRs citados.
- **É trocado por marcador:** caminho da máquina, nome de usuário, e-mail
  que não seja `@example.com`, link do repositório e nome da empresa. Se
  algum desses sobrar depois da troca, o script falha e não grava o
  arquivo.

Os dois trechos vêm da mesma sessão, em 10/12/2026: o início e o fim do
ciclo das skills. O primeiro mostra o padrão feito à mão; o segundo, as
duas skills usadas juntas e ajustadas depois. O que aconteceu entre eles
está nos PRs #4 a #10 e no `AI_USAGE.md`, seção 5.

Depois de gerados, foram lidos por inteiro antes do commit.

## Índice
| Arquivo | O que mostra | Skill usada |
|---|---|---|
| `2026-12-10-01-department-sem-skill.md` | Department feito à mão (PR #3): lacunas da spec com trade-off, duas falhas pegas pelos testes, a regra de rollback de migration pedida no meio do caminho | nenhuma (é o padrão de onde a skill sai) |
| `2026-12-10-02-inativacao-com-as-duas-skills.md` | Primeiro uso da `domain-event` com a `new-use-case` (PR #11): três lacunas, trava provada por sabotagem, correção de uma afirmação não conferida e o ajuste das duas skills (PR #12) | `domain-event`, `new-use-case` |
