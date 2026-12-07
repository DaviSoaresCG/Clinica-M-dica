INSERT INTO perfil (nome) VALUES ('ADMIN');
INSERT INTO perfil (nome) VALUES ('SECRETARIA');
INSERT INTO perfil (nome) VALUES ('MEDICO');
INSERT INTO perfil (nome) VALUES ('PACIENTE');

INSERT INTO usuario (login, password, ativo) VALUES ('admin', '$2a$10$q4kh3aImFBW/rEA4/3Vo7eyJ0WVin5dyyCdWQDw9oWcsiMXkW8bfa', true);
INSERT INTO usuario (login, password, ativo) VALUES ('secretaria', '$2a$10$q4kh3aImFBW/rEA4/3Vo7eyJ0WVin5dyyCdWQDw9oWcsiMXkW8bfa', true);
INSERT INTO usuario (login, password, ativo) VALUES ('medico1', '$2a$10$q4kh3aImFBW/rEA4/3Vo7eyJ0WVin5dyyCdWQDw9oWcsiMXkW8bfa', true);
INSERT INTO usuario (login, password, ativo) VALUES ('medico2', '$2a$10$q4kh3aImFBW/rEA4/3Vo7eyJ0WVin5dyyCdWQDw9oWcsiMXkW8bfa', true);
INSERT INTO usuario (login, password, ativo) VALUES ('paciente1', '$2a$10$q4kh3aImFBW/rEA4/3Vo7eyJ0WVin5dyyCdWQDw9oWcsiMXkW8bfa', true);
INSERT INTO usuario (login, password, ativo) VALUES ('paciente2', '$2a$10$q4kh3aImFBW/rEA4/3Vo7eyJ0WVin5dyyCdWQDw9oWcsiMXkW8bfa', true);

INSERT INTO usuario_perfil (usuario_id, perfil_id) VALUES (1, 1);
INSERT INTO usuario_perfil (usuario_id, perfil_id) VALUES (2, 2);
INSERT INTO usuario_perfil (usuario_id, perfil_id) VALUES (3, 3);
INSERT INTO usuario_perfil (usuario_id, perfil_id) VALUES (4, 3);
INSERT INTO usuario_perfil (usuario_id, perfil_id) VALUES (5, 4);
INSERT INTO usuario_perfil (usuario_id, perfil_id) VALUES (6, 4);

INSERT INTO tb_pessoa (tipo_pessoa, nome, cpf, email, telefone, crm, usuario_id) VALUES ('MEDICO', 'Dra. Laura Alcântara', '11122233344', 'laura@medicina.com', '63991055232', '123456', 3);
INSERT INTO tb_pessoa (tipo_pessoa, nome, cpf, email, telefone, crm, usuario_id) VALUES ('MEDICO', 'Dr. Carlos Eduardo', '22233344455', 'carlos@medicina.com', '63984001234', '654321', 4);

INSERT INTO tb_pessoa (tipo_pessoa, nome, cpf, email, telefone, convenio, usuario_id) VALUES ('PACIENTE', 'Davi Soares', '33344455566', 'davi@email.com', '63992008888', 'Unimed', 5);
INSERT INTO tb_pessoa (tipo_pessoa, nome, cpf, email, telefone, convenio, usuario_id) VALUES ('PACIENTE', 'Maria Oliveira', '44455566677', 'maria@email.com', '63981112222', 'Bradesco Saúde', 6);

INSERT INTO tb_pessoa (tipo_pessoa, razao_social, cnpj, email, telefone) VALUES ('PJ', 'Hospital e Maternidade Vida S.A.', '12345678000199', 'contato@hospitalvida.com.br', '6332150000');
INSERT INTO tb_pessoa (tipo_pessoa, nome, cpf, email, telefone, usuario_id) VALUES ('SECRETARIA', 'Secretária Ana Beatriz', '55544433322', 'secretaria@consultoriovida.com.br', '63991002030', 2);

INSERT INTO tb_consulta (date, value, observation, medico_id, paciente_id) VALUES ('2026-09-15 14:30:00', 250.00, 'Consulta de rotina', 1, 3);
INSERT INTO tb_consulta (date, value, observation, medico_id, paciente_id) VALUES ('2026-09-16 10:00:00', 300.00, 'Retorno pós-exames', 2, 4);

INSERT INTO tb_agenda (medico_id, data, horario, status) VALUES (1, CURRENT_DATE, '10:00:00', 'DISPONIVEL');
INSERT INTO tb_agenda (medico_id, data, horario, status) VALUES (1, '2026-12-10', '09:00:00', 'DISPONIVEL');
INSERT INTO tb_agenda (medico_id, data, horario, status) VALUES (2, '2026-12-11', '14:00:00', 'DISPONIVEL');

INSERT INTO tb_valor_consulta_medico (medico_id, valor, data_inicio_vigencia, data_fim_vigencia) VALUES (1, 220.00, '2026-01-01 00:00:00', '2026-06-30 23:59:59');
INSERT INTO tb_valor_consulta_medico (medico_id, valor, data_inicio_vigencia, data_fim_vigencia) VALUES (1, 280.00, '2026-07-01 00:00:00', NULL);
INSERT INTO tb_valor_consulta_medico (medico_id, valor, data_inicio_vigencia, data_fim_vigencia) VALUES (2, 350.00, '2026-01-01 00:00:00', NULL);
