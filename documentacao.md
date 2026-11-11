# EduControl — especificação implementada

## Objetivo e usuários

O EduControl substitui listas de papel por uma rotina digital de presença e alimentação escolar, com consultas, relatórios, exportação e controle de acesso. Os perfis são **Administrador**, **Professor** e **Merendeira / equipe da alimentação**.

## Rotas

`/` Dashboard · `/alunos` · `/presenca` · `/alimentacao` · `/refeicao-rapida` · `/relatorios` · `/exportar` · `/admin/usuarios` · `/configuracoes`.

## Requisitos funcionais

- RF01 Login obrigatório, validação de credenciais e mensagem genérica para falha.
- RF02 Dashboard com contagens diárias, percentual de presença, refeições e turmas sem chamada.
- RF03 Cadastro, busca, edição, filtros, histórico e inativação de alunos.
- RF04 Chamada diária por turma com estados presente, ausente ou justificado, observação e marcação em massa.
- RF05 Planejamento de cardápio e quantidade, registro de refeições e cálculo de sobras.
- RF06 Registro rápido por matrícula ou nome, com validação e desfazer.
- RF07 Relatórios por período, turma, aluno e refeição; frequência, faltas, justificativas e totais de alimentação.
- RF08 Exportação CSV e Excel com filtros e trilha de auditoria.
- RF09 Administração de contas, perfis e turmas; configurações escolares e auditoria recente.

## Regras de negócio

- A matrícula do aluno é única. Aluno que saiu é inativado e nunca excluído; o histórico fica preservado.
- Existe uma chamada por turma e data. Novo salvamento substitui os registros anteriores e guarda quem alterou.
- Professor só consulta e registra as turmas vinculadas à conta. Somente Administrador edita chamadas em datas passadas.
- Refeição só pode ser registrada para aluno ativo com presença salva. Não se duplica aluno, data e tipo de refeição.
- Restrições alimentares aparecem nas telas da alimentação. Refeições guardam origem, horário e usuário responsável.
- Somente Administrador gerencia usuários e configurações, e deve existir sempre ao menos um Administrador ativo.
- Auditoria registra usuário, instante, ação, área e detalhes para chamadas, alimentação, usuários, configurações e exportações.
- Relatórios e arquivos respeitam as turmas autorizadas ao perfil.

## Dados e segurança

Entidades centrais: Aluno, Presença, Refeição e Usuário. Chamada, Plano de Refeição, Configuração e Auditoria são tabelas auxiliares necessárias às regras de unicidade, cardápio, ajustes e rastreabilidade. Credenciais usam PBKDF2-HMAC-SHA256 com salt individual; o navegador recebe cookie HttpOnly e operações de escrita exigem token CSRF. Dados de demonstração são fictícios. Em produção, use HTTPS, banco persistente, segredo de sessão protegido e política de retenção para dados de menores.

## Fluxo diário

Professor seleciona turma/data, marca exceções e salva a chamada. No horário da merenda, cozinha planeja cardápio/quantidade e registra a refeição pela lista ou pelo balcão rápido. A coordenação consulta relatórios e exporta somente os dados necessários.

## Execução local

`mvnw.cmd spring-boot:run` no Windows; depois abrir `http://localhost:8081`. H2 em memória é reiniciado a cada execução. Acesso demo: `admin`, `professor` ou `merendeira`; senha `EduControl@2026`.
