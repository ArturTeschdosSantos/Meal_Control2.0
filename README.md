# Sistema de Gerenciamento de Clínica Médica

Aplicação Java 17 com Spring Boot, Spring MVC, Spring Data JPA e H2. O sistema inclui login, painel web, cadastro de pacientes e médicos, pesquisa de pacientes e agenda de consultas. Os módulos escolares que já existiam no projeto continuam disponíveis.

## Executar

No PowerShell, na pasta do projeto:

```powershell
.\mvnw.cmd spring-boot:run
```

Abra [http://localhost:8081](http://localhost:8081). O banco H2 fica em memória e é recriado ao iniciar a aplicação.

## Acesso de demonstração

- Usuário: `admin`
- Senha: `Clinica@2026`

Há também os usuários `recepcao` e `coordenacao`, com a mesma senha de demonstração. Troque credenciais e a chave de criptografia antes de usar dados reais.

## API da clínica

Faça login por `POST /api/auth/login` com JSON `{"username":"admin","password":"Clinica@2026"}`. A sessão é mantida por cookie HttpOnly. Para operações que alteram dados, envie o `csrfToken` da resposta no cabeçalho `X-CSRF-TOKEN`.

| Método | Rota | Ação |
| --- | --- | --- |
| GET | `/api/auth/me` | Usuário autenticado |
| POST | `/api/auth/logout` | Encerrar sessão |
| GET | `/api/patients?q=ana` | Listar e pesquisar pacientes |
| POST / PUT / DELETE | `/api/patients[/{id}]` | Gerenciar pacientes |
| GET | `/api/physicians` | Listar médicos |
| POST / PUT / DELETE | `/api/physicians[/{id}]` | Gerenciar médicos |
| GET | `/api/appointments` | Listar consultas em ordem de data e horário |
| POST / PUT / DELETE | `/api/appointments[/{id}]` | Gerenciar consultas |

Todos os endpoints da clínica exigem login, exceto `POST /api/auth/login`. Alterações exigem token CSRF. CRM é único; o mesmo médico não pode ter duas consultas no mesmo horário. Paciente ou médico com consulta vinculada não pode ser excluído.

## Proteção de dados

As senhas são armazenadas com PBKDF2-HMAC-SHA256 e salt individual. Dados pessoais dos pacientes são criptografados com AES-GCM ao salvar. Defina `CLINIC_DATA_KEY` com uma chave longa e secreta fora do código; a chave padrão existe apenas para desenvolvimento. Em produção, use HTTPS e configure `SESSION_COOKIE_SECURE=true`. Os registros iniciais são fictícios.

## Banco, DER e documentação

- `clinica_medica.sql`: criação e população do banco PostgreSQL, com três registros por tabela.
- `DER_Clinica_Medica.mmd`: diagrama ER em Mermaid.
- `documentacao.md`: requisitos, regras de negócio e instruções do sistema.

O arquivo `src/main/resources/data.sql` também popula o H2 local, incluindo tabelas dos módulos que já existiam no projeto.

## APIs existentes

Os módulos de alunos e refeitórios continuam disponíveis em `/students` e `/cafeteria`. O health check fica em `GET /health`.
