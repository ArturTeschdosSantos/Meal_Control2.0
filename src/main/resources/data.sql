INSERT INTO clinic_users (username, display_name, email, role, classrooms, active, password_hash) VALUES
('admin', 'Administradora EduControl', 'admin@educontrol.local', 'ADMIN', '', TRUE, 'pbkdf2$210000$dbaa2b829deb74d4424ce9203b23cf29$20e2d20d4f8ac1f0f3249b2881d2f41a390e9364ec836e8da3a0452ec16eeb57'),
('professor', 'Professora Ana', 'professor@educontrol.local', 'TEACHER', 'A1,B1', TRUE, 'pbkdf2$210000$350f9551e80e5bdcf9fee08d82e6c26e$97d6411696e0e32102b3106b793651cb8761bc3e1bbda67e635941e00a5eeed1'),
('merendeira', 'Equipe da Cozinha', 'cozinha@educontrol.local', 'KITCHEN', '', TRUE, 'pbkdf2$210000$4c849df3c76a99fa65ab2b84264c2c15$6f4b2fb111a984bb5664da053e826d45ebcc1bc600cf2f10ad8f7d67e41297b3');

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
INSERT INTO students (id, name, registration, classroom, turn, active) VALUES
('40000000-0000-0000-0000-000000000001', 'Estudante Um', 'DEMO-001', 'A1', 'MORNING', TRUE),
('40000000-0000-0000-0000-000000000002', 'Estudante Dois', 'DEMO-002', 'A2', 'AFTERNOON', TRUE),
('40000000-0000-0000-0000-000000000003', 'Estudante Três', 'DEMO-003', 'B1', 'MORNING', TRUE);

INSERT INTO cafeteria (id, name, location, opening_time, closing_time, active) VALUES
('50000000-0000-0000-0000-000000000001', 'Refeitório Central', 'Bloco A', '07:00', '18:00', TRUE),
('50000000-0000-0000-0000-000000000002', 'Cantina Norte', 'Bloco B', '08:00', '17:00', TRUE),
('50000000-0000-0000-0000-000000000003', 'Cantina Sul', 'Bloco C', '08:00', '16:00', TRUE);

INSERT INTO importacao_excel (nome_arquivo, dados_json, criado_em) VALUES
('demonstracao_1.xlsx', '[]', CURRENT_TIMESTAMP),
('demonstracao_2.xlsx', '[]', CURRENT_TIMESTAMP),
('demonstracao_3.xlsx', '[]', CURRENT_TIMESTAMP);
