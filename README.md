# EduControl

Aplicação web para presença escolar e alimentação, feita com Java 17, Spring Boot, Spring MVC, Spring Data JPA e PostgreSQL. A interface é responsiva e usa português do Brasil.

## Executar

Antes de iniciar, crie o banco PostgreSQL `mealcontrol` e configure a senha com a variável `DB_PASSWORD` ou em `config/application-local.properties` (arquivo local ignorado pelo Git). Veja [POSTGRESQL.md](POSTGRESQL.md). Os testes continuam isolados em H2.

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

`/` Dashboard · `/alunos` · `/presenca` · `/alimentacao` · `/refeicao-rapida` · `/relatorios` · `/exportar` · `/importar` · `/admin/usuarios` · `/configuracoes`.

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
- `src/main/resources/data.sql`: dados fictícios para os testes em H2.
- `src/main/resources/data-postgresql.sql`: contas iniciais, sem sobrescrever contas existentes.
- `src/main/resources/data-demo-postgresql.sql`: 30 alunos fictícios, sem duplicar matrículas.
- [Manual acadêmico](docs/EduControl_Manual_Academico.pdf): instruções de uso e roteiro de apresentação.
- [Planilha de testes](examples/Alunos_Ficticios_30.xlsx): exemplo de cadastro para importação.
- [Configuração PostgreSQL](POSTGRESQL.md): conexão, persistência e carga inicial.

O PostgreSQL conserva os registros ao reiniciar a aplicação. A carga inicial inclui 15 alunos da manhã e 15 da tarde. Vincule essas turmas ao professor para consultá-las com esse perfil. As matrículas da planilha já são inseridas pela carga inicial; para testar nova importação, utilize matrículas diferentes. Em produção, configure HTTPS, cookie seguro (`SESSION_COOKIE_SECURE=true`), gestão de segredos e controles de acesso adequados para dados de menores.
