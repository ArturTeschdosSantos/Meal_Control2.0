# PostgreSQL no EduControl

A aplicação utiliza PostgreSQL local na porta 5432 e o banco `mealcontrol` por padrão. A conexão pode ser substituída pela variável `DB_URL` (formato `jdbc:postgresql://localhost:5432/mealcontrol`). O usuário está configurado em `spring.datasource.username`; a senha foi preservada em `config/application-local.properties`, ignorado pelo Git. Em outra instalação, defina `DB_PASSWORD` ou crie esse arquivo local com `spring.datasource.password=SUA_SENHA`.

O banco deve existir e o usuário configurado precisa ter acesso e permissão para criar as tabelas. Ajuste usuário e banco conforme sua instalação. Não publique senhas no GitHub.

O Hibernate usa `update`: cria ou atualiza a estrutura sem apagar os registros ao encerrar. Não use `create` ou `create-drop` para dados que deseja manter. Os testes continuam isolados em H2.

## Alunos fictícios

A carga de demonstração inclui 30 alunos fictícios identificados por UUID, com nome, turma, turno e orientação alimentar.

Para desativar a carga fictícia nas próximas inicializações, defina `DB_INIT_SCRIPTS=classpath:data-postgresql.sql`. Isso não remove os alunos já inseridos.

As contas iniciais são criadas somente quando não existem. As senhas de contas existentes são preservadas.

## Executar

Com o PostgreSQL iniciado e a conexão configurada, execute `./mvnw spring-boot:run` (Windows: `./mvnw.cmd spring-boot:run`) e abra `http://localhost:8081`. A aplicação precisa ser reiniciada após mudar a configuração de conexão.

Dados mantidos somente no H2 em memória não são migrados automaticamente. Exporte-os antes de encerrar uma instância H2 se precisar preservá-los.

## Atualização para 1.1

O cadastro usa nome de chamada, turma, turno e restrição alimentar opcional. Presença e refeições continuam vinculadas ao UUID do aluno. A atualização permite novos cadastros sem matrícula em bancos da versão 1.0. Valores antigos de matrícula, nascimento, responsável e telefone podem continuar no banco e nos backups. A aplicação escolar deixa de consultá-los.
