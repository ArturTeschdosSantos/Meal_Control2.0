-- Sistema de Gerenciamento de Clínica Médica (PostgreSQL)
CREATE TABLE IF NOT EXISTS clinic_users (
    username VARCHAR(80) PRIMARY KEY,
    display_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS patients (
    id UUID PRIMARY KEY,
    name VARCHAR(512) NOT NULL,
    birth_date VARCHAR(128),
    phone VARCHAR(128),
    email VARCHAR(512),
    notes VARCHAR(1600)
);

CREATE TABLE IF NOT EXISTS physicians (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    crm VARCHAR(30) NOT NULL UNIQUE,
    specialty VARCHAR(100) NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(160)
);

CREATE TABLE IF NOT EXISTS appointments (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL REFERENCES patients(id),
    physician_id UUID NOT NULL REFERENCES physicians(id),
    appointment_date DATE NOT NULL,
    appointment_time TIME NOT NULL,
    status VARCHAR(30) NOT NULL,
    notes VARCHAR(500),
    CONSTRAINT uk_appointment_physician_slot UNIQUE (physician_id, appointment_date, appointment_time)
);

INSERT INTO clinic_users (username, display_name, password_hash) VALUES
('admin', 'Administrador da Clínica', 'pbkdf2$210000$26810e3f1fc16c1b4229d4042e9373f1$0d5c5e7731d6a840f8c419ed0f384122b5ea962d160532a3a38c33572c18d7c9'),
('recepcao', 'Equipe de Recepção', 'pbkdf2$210000$2a3ce086ff30768c91aa672ae8ab073d$f0c719e63350f6d633ad8627a39b8f9f2d557bc22d70cb57de1b0bfbf47ced72'),
('coordenacao', 'Coordenação Médica', 'pbkdf2$210000$435ea8c2acbe255e678a708adc2ff2c4$f91e13c9d2026b538de9854fc9d45e7e20a70452817d99068fc3816789146370')
ON CONFLICT (username) DO NOTHING;

INSERT INTO patients (id, name, birth_date, phone, email) VALUES
('10000000-0000-0000-0000-000000000001', 'Ana Souza', '1988-05-12', '(11) 99999-1001', 'ana@example.com'),
('10000000-0000-0000-0000-000000000002', 'Bruno Lima', '1975-09-21', '(11) 99999-1002', 'bruno@example.com'),
('10000000-0000-0000-0000-000000000003', 'Carla Mendes', '1992-02-03', '(11) 99999-1003', 'carla@example.com')
ON CONFLICT (id) DO NOTHING;

INSERT INTO physicians (id, name, crm, specialty, phone, email) VALUES
('20000000-0000-0000-0000-000000000001', 'Dra. Helena Costa', 'CRM-SP 100001', 'Clínica Geral', '(11) 98888-1001', 'helena@clinica.example'),
('20000000-0000-0000-0000-000000000002', 'Dr. Marcos Alves', 'CRM-SP 100002', 'Cardiologia', '(11) 98888-1002', 'marcos@clinica.example'),
('20000000-0000-0000-0000-000000000003', 'Dra. Sofia Rocha', 'CRM-SP 100003', 'Dermatologia', '(11) 98888-1003', 'sofia@clinica.example')
ON CONFLICT (id) DO NOTHING;

INSERT INTO appointments (id, patient_id, physician_id, appointment_date, appointment_time, status) VALUES
('30000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', '2026-12-01', '09:00', 'AGENDADA'),
('30000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000002', '2026-12-01', '10:00', 'AGENDADA'),
('30000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000003', '2026-12-02', '11:00', 'AGENDADA')
ON CONFLICT (id) DO NOTHING;
