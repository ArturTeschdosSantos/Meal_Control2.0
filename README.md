# EduControl

Aplicação web para presença escolar e alimentação, feita com Java 17, Spring Boot, Spring MVC, Spring Data JPA e H2. A interface é responsiva e usa português do Brasil.

## Executar

No PowerShell, na pasta do projeto:

```powershell
.\mvnw.cmd spring-boot:run
```

Não compile `EduControlApplication.java` diretamente com `javac`: a aplicação depende do Spring Boot e precisa das dependências configuradas pelo Maven. Para compilar e executar em uma única etapa, use o comando acima a partir da raiz do projeto.

Abra `http://localhost:8081`.

Se houver classes compiladas de uma versão anterior (por exemplo, erro de entidade `Cafeteria` duplicada), pare a aplicação e execute `.\mvnw.cmd clean spring-boot:run` para recompilar do zero. Na IDE, abra a pasta raiz como projeto Maven e use o JDK 17.

## Testes

```powershell
.\mvnw.cmd clean verify
```

Os testes das APIs antigas ativam o perfil `legacy` e usam banco vazio. Os testes do EduControl verificam a inicialização com os dados de demonstração, login, cadastro de alunos, presença, refeições e acesso direto às páginas.

## Usuários de demonstração

| Login | Perfil | Turmas |
| --- | --- | --- |
| `admin` | Administrador | Todas |
| `professor` | Professor | A1, B1 |
| `merendeira` | Merendeira / cozinha | Alimentação |

A senha inicial dos três perfis é `EduControl@2026`. Altere as senhas antes de qualquer uso real.

## Rotas da aplicação

`/` Dashboard · `/alunos` · `/presenca` · `/alimentacao` · `/refeicao-rapida` · `/relatorios` · `/exportar` · `/admin/usuarios` · `/configuracoes`.

As APIs autenticadas ficam sob `/api`. Login: `POST /api/auth/login`. Requisições que alteram dados recebem o token `csrfToken` da resposta no cabeçalho `X-CSRF-TOKEN`.

## Regras implementadas

- Matrícula única; alunos são inativados, preservando histórico.
- Uma chamada por turma e data; novo salvamento substitui a anterior e registra auditoria.
- Professores só consultam e registram as turmas vinculadas; datas passadas ficam restritas ao Administrador.
- Refeição exige presença na chamada salva e possui unicidade por aluno, data e tipo.
- Filtros de relatório e exportação respeitam as turmas autorizadas.
- O sistema registra usuário, data/hora, ação e detalhes de chamadas, refeições, usuários, configurações e exportações.
- O último administrador ativo não pode ser desativado.

## Arquivos de apoio

- `documentacao.md`: requisitos, regras e fluxo de uso.
- `DER_EduControl.mmd`: diagrama ER em Mermaid.
- `src/main/resources/data.sql`: dados fictícios de demonstração para execução local.

O H2 fica em memória e é recriado ao iniciar. Em produção, configure banco persistente, HTTPS, cookie seguro (`SESSION_COOKIE_SECURE=true`), gestão de segredos e controles de acesso adequados para dados de menores.
