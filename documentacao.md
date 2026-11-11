# Sistema de Gerenciamento de Clínica Médica

## Objetivo

Organizar o cadastro de pacientes e médicos e o agendamento de consultas, reduzindo duplicidades e facilitando o acompanhamento dos atendimentos.

## Usuários

Equipe de recepção, coordenação médica e administração da clínica. O sistema exige autenticação antes de liberar os recursos de gerenciamento.

## Requisitos funcionais

- **RF01:** autenticar usuário e senha e informar falha sem revelar qual credencial está incorreta.
- **RF02:** cadastrar, listar, alterar e excluir pacientes sem consultas vinculadas.
- **RF03:** pesquisar pacientes por parte do nome.
- **RF04:** cadastrar, listar, alterar e excluir médicos sem consultas vinculadas; CRM é único.
- **RF05:** cadastrar, listar, alterar e excluir consultas, associando paciente, médico, data e horário.
- **RF06:** exibir consultas em ordem cronológica e impedir dois atendimentos do mesmo médico no mesmo horário.
- **RF07:** apresentar o usuário autenticado, navegação entre módulos e opção de encerrar a sessão.

## Regras de negócio e segurança

- Usuários, pacientes, médicos e consultas têm pelo menos três registros de demonstração.
- Senhas são armazenadas como derivação PBKDF2-HMAC-SHA256 com salt individual e não em texto simples. Credenciais incorretas retornam a mesma mensagem.
- Nome, nascimento, telefone, e-mail e observações dos pacientes cadastrados/alterados pelo sistema são criptografados com AES-GCM antes da gravação. A chave é lida de `CLINIC_DATA_KEY`; a chave incluída por padrão serve somente para desenvolvimento. A busca por nome filtra os dados já descriptografados na aplicação, após a autenticação. Os registros SQL pré-carregados são fictícios e servem apenas para demonstração.
- Os endpoints `/api/**` exigem sessão; requisições que alteram dados exigem token CSRF associado à sessão.
- Cookie de sessão é HttpOnly e SameSite=Lax. Em produção, usar HTTPS, chave de sessão segura e banco gerenciado com criptografia e backups protegidos.
- Pacientes e médicos referenciados por consultas não podem ser excluídos antes de resolver os vínculos.
- Dados de demonstração não são dados reais de pacientes.

## Modelo de dados

O DER está em `DER_Clinica_Medica.mmd`; a criação e população do banco está em `clinica_medica.sql`.

## Execução local

Execute `mvnw.cmd spring-boot:run` (Windows) ou `./mvnw spring-boot:run` (Linux/macOS) e abra `http://localhost:8081/`.

Usuário de demonstração: `admin`

Senha: `Clinica@2026`

O projeto usa H2 em memória por padrão. Para outro banco, configure `DB_URL` e `DB_PASSWORD`, ajuste o driver se necessário e use o script PostgreSQL. Em produção, habilite cookie seguro por HTTPS (`SESSION_COOKIE_SECURE=true`), configure TLS, armazenamento criptografado e gestão própria de usuários. Troque as credenciais de demonstração antes de qualquer implantação.
