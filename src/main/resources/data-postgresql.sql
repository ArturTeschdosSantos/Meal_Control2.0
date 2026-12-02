-- Compatibilidade com a coluna obrigatória existente na versão 1.0.
DO 'BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = current_schema() AND table_name = ''students''
                 AND column_name = ''registration'' AND is_nullable = ''NO'') THEN
        ALTER TABLE students ALTER COLUMN registration DROP NOT NULL;
    END IF;
END';

-- Contas iniciais: preserva contas e senhas já cadastradas.
INSERT INTO clinic_users (username, display_name, email, role, classrooms, active, password_hash) VALUES
('admin', 'Administradora EduControl', 'admin@educontrol.local', 'ADMIN', '', TRUE, 'pbkdf2$210000$dbaa2b829deb74d4424ce9203b23cf29$20e2d20d4f8ac1f0f3249b2881d2f41a390e9364ec836e8da3a0452ec16eeb57'),
('professor', 'Professora Ana', 'professor@educontrol.local', 'TEACHER', 'A1,B1', TRUE, 'pbkdf2$210000$350f9551e80e5bdcf9fee08d82e6c26e$97d6411696e0e32102b3106b793651cb8761bc3e1bbda67e635941e00a5eeed1'),
('merendeira', 'Equipe da Cozinha', 'cozinha@educontrol.local', 'KITCHEN', '', TRUE, 'pbkdf2$210000$4c849df3c76a99fa65ab2b84264c2c15$6f4b2fb111a984bb5664da053e826d45ebcc1bc600cf2f10ad8f7d67e41297b3')
ON CONFLICT (username) DO NOTHING;
