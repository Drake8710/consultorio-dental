ALTER TABLE service ADD COLUMN code VARCHAR(32);
ALTER TABLE service ADD COLUMN category VARCHAR(60) NOT NULL DEFAULT 'General';
CREATE UNIQUE INDEX service_code_unique_idx ON service(code) WHERE code IS NOT NULL;
ALTER TABLE quote ADD COLUMN discount NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK(discount >= 0);
ALTER TABLE appointment ADD COLUMN service_id BIGINT REFERENCES service(id);
ALTER TABLE appointment ADD COLUMN reminder_email_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE appointment ADD COLUMN reminder_whatsapp_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE appointment_reminder ADD COLUMN last_error TEXT;
CREATE TABLE auth_session (token_hash CHAR(64) PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES app_user(id), expires_at TIMESTAMPTZ NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE INDEX auth_session_expiry_idx ON auth_session(expires_at);
INSERT INTO app_role(name) VALUES ('ADMIN'),('DENTIST'),('RECEPTION') ON CONFLICT DO NOTHING;
INSERT INTO app_permission(module,action)
SELECT module, action FROM (VALUES
 ('patients','read'),('patients','write'),('patients','delete'),('clinical','read'),('clinical','write'),
 ('appointments','read'),('appointments','write'),('appointments','delete'),('services','read'),('services','write'),('services','delete'),
 ('quotes','read'),('quotes','write'),('quotes','delete'),('users','read'),('users','write'),('users','delete')
) AS p(module,action) ON CONFLICT DO NOTHING;
INSERT INTO role_permission(role_id,permission_id)
SELECT r.id,p.id FROM app_role r CROSS JOIN app_permission p WHERE r.name='ADMIN' ON CONFLICT DO NOTHING;
INSERT INTO role_permission(role_id,permission_id)
SELECT r.id,p.id FROM app_role r JOIN app_permission p ON p.module IN ('patients','clinical','appointments','services','quotes') WHERE r.name='DENTIST' ON CONFLICT DO NOTHING;
INSERT INTO role_permission(role_id,permission_id)
SELECT r.id,p.id FROM app_role r JOIN app_permission p ON (p.module='patients' AND p.action IN ('read','write')) OR (p.module='appointments' AND p.action IN ('read','write')) OR (p.module='quotes' AND p.action='read') WHERE r.name='RECEPTION' ON CONFLICT DO NOTHING;
INSERT INTO service(name,code,category,description,price,cost,duration_minutes,active) VALUES
 ('Consulta de valoración','OD-101','Diagnóstico','Evaluación y plan inicial',450,150,45,TRUE),
 ('Limpieza dental','OD-102','Preventiva','Profilaxis y pulido',650,240,45,TRUE),
 ('Restauración con resina','OD-204','Restaurativa','Restauración por pieza',850,310,60,TRUE),
 ('Radiografía periapical','OD-105','Diagnóstico','Estudio por pieza',250,90,15,TRUE),
 ('Extracción simple','OD-305','Cirugía','Extracción de pieza dental',1200,500,60,TRUE),
 ('Blanqueamiento en clínica','OD-410','Estética','Sesión en consultorio',3500,1300,90,TRUE),
 ('Sellador de fosetas','OD-108','Preventiva','Aplicación por pieza',390,145,30,FALSE)
ON CONFLICT DO NOTHING;
