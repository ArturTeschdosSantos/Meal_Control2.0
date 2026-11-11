INSERT INTO clinic_users (username, display_name, password_hash) VALUES
('admin', 'Administrador da Clínica', 'pbkdf2$210000$26810e3f1fc16c1b4229d4042e9373f1$0d5c5e7731d6a840f8c419ed0f384122b5ea962d160532a3a38c33572c18d7c9'),
('recepcao', 'Equipe de Recepção', 'pbkdf2$210000$2a3ce086ff30768c91aa672ae8ab073d$f0c719e63350f6d633ad8627a39b8f9f2d557bc22d70cb57de1b0bfbf47ced72'),
('coordenacao', 'Coordenação Médica', 'pbkdf2$210000$435ea8c2acbe255e678a708adc2ff2c4$f91e13c9d2026b538de9854fc9d45e7e20a70452817d99068fc3816789146370');

INSERT INTO patients (id, name, birth_date, phone, email, notes) VALUES
('10000000-0000-0000-0000-000000000001', 'Ana Souza', '1988-05-12', '(11) 99999-1001', 'ana@example.com', NULL),
('10000000-0000-0000-0000-000000000002', 'Bruno Lima', '1975-09-21', '(11) 99999-1002', 'bruno@example.com', NULL),
('10000000-0000-0000-0000-000000000003', 'Carla Mendes', '1992-02-03', '(11) 99999-1003', 'carla@example.com', NULL);

INSERT INTO physicians (id, name, crm, specialty, phone, email) VALUES
('20000000-0000-0000-0000-000000000001', 'Dra. Helena Costa', 'CRM-SP 100001', 'Clínica Geral', '(11) 98888-1001', 'helena@clinica.example'),
('20000000-0000-0000-0000-000000000002', 'Dr. Marcos Alves', 'CRM-SP 100002', 'Cardiologia', '(11) 98888-1002', 'marcos@clinica.example'),
('20000000-0000-0000-0000-000000000003', 'Dra. Sofia Rocha', 'CRM-SP 100003', 'Dermatologia', '(11) 98888-1003', 'sofia@clinica.example');

INSERT INTO appointments (id, patient_id, physician_id, appointment_date, appointment_time, status, notes) VALUES
('30000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '2026-12-01', '09:00:00', 'AGENDADA', NULL),
('30000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000002', '2026-12-01', '10:00:00', 'AGENDADA', NULL),
('30000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000003', '2026-12-02', '11:00:00', 'AGENDADA', NULL);

-- Também deixa os recursos escolares existentes com dados mínimos de demonstração.
INSERT INTO students (id, name, registration, classroom, turn) VALUES
('40000000-0000-0000-0000-000000000001', 'Estudante Um', 'DEMO-001', 'A1', 'MORNING'),
('40000000-0000-0000-0000-000000000002', 'Estudante Dois', 'DEMO-002', 'A2', 'AFTERNOON'),
('40000000-0000-0000-0000-000000000003', 'Estudante Três', 'DEMO-003', 'B1', 'MORNING');

INSERT INTO cafeteria (id, name, location, opening_time, closing_time, active) VALUES
('50000000-0000-0000-0000-000000000001', 'Refeitório Central', 'Bloco A', '07:00', '18:00', TRUE),
('50000000-0000-0000-0000-000000000002', 'Cantina Norte', 'Bloco B', '08:00', '17:00', TRUE),
('50000000-0000-0000-0000-000000000003', 'Cantina Sul', 'Bloco C', '08:00', '16:00', TRUE);

INSERT INTO importacao_excel (nome_arquivo, dados_json, criado_em) VALUES
('demonstracao_1.xlsx', '[]', CURRENT_TIMESTAMP),
('demonstracao_2.xlsx', '[]', CURRENT_TIMESTAMP),
('demonstracao_3.xlsx', '[]', CURRENT_TIMESTAMP);
