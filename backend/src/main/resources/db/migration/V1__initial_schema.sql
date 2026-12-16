CREATE TABLE app_user (
  id BIGSERIAL PRIMARY KEY, username VARCHAR(80) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL, full_name VARCHAR(160) NOT NULL,
  email VARCHAR(180), active BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE app_role (id BIGSERIAL PRIMARY KEY, name VARCHAR(40) NOT NULL UNIQUE);
CREATE TABLE app_permission (id BIGSERIAL PRIMARY KEY, module VARCHAR(50) NOT NULL, action VARCHAR(30) NOT NULL, UNIQUE(module, action));
CREATE TABLE user_role (user_id BIGINT NOT NULL REFERENCES app_user(id), role_id BIGINT NOT NULL REFERENCES app_role(id), PRIMARY KEY(user_id, role_id));
CREATE TABLE role_permission (role_id BIGINT NOT NULL REFERENCES app_role(id), permission_id BIGINT NOT NULL REFERENCES app_permission(id), PRIMARY KEY(role_id, permission_id));
CREATE TABLE patient (
  id BIGSERIAL PRIMARY KEY, first_name VARCHAR(100) NOT NULL, last_name VARCHAR(120) NOT NULL,
  birth_date DATE, blood_type VARCHAR(4), sex VARCHAR(24), phone VARCHAR(30), email VARCHAR(180),
  address TEXT, emergency_contact VARCHAR(180), active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX patient_name_idx ON patient(last_name, first_name);
CREATE TABLE medical_history (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL UNIQUE REFERENCES patient(id), allergies TEXT, conditions TEXT, medications TEXT, notes TEXT);
CREATE TABLE dental_history (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL UNIQUE REFERENCES patient(id), previous_treatments TEXT, hygiene_habits TEXT, notes TEXT);
CREATE TABLE clinical_note (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL REFERENCES patient(id), author_id BIGINT REFERENCES app_user(id), note_type VARCHAR(30) NOT NULL, body TEXT NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE diagnosis (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL REFERENCES patient(id), tooth_code VARCHAR(8), description TEXT NOT NULL, diagnosed_on DATE NOT NULL DEFAULT CURRENT_DATE);
CREATE TABLE treatment (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL REFERENCES patient(id), service_id BIGINT, status VARCHAR(24) NOT NULL, notes TEXT, started_on DATE, completed_on DATE);
CREATE TABLE odontogram_entry (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL REFERENCES patient(id), tooth_code VARCHAR(8) NOT NULL, surface VARCHAR(20), condition VARCHAR(50) NOT NULL, notes TEXT, updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(patient_id, tooth_code, surface));
CREATE TABLE patient_file (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL REFERENCES patient(id), file_type VARCHAR(24) NOT NULL, file_name VARCHAR(255) NOT NULL, storage_key TEXT NOT NULL, uploaded_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE consent (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL REFERENCES patient(id), consent_type VARCHAR(80) NOT NULL, signed_at TIMESTAMPTZ, file_id BIGINT REFERENCES patient_file(id));
CREATE TABLE service (id BIGSERIAL PRIMARY KEY, name VARCHAR(140) NOT NULL, description TEXT, price NUMERIC(12,2) NOT NULL CHECK(price >= 0), cost NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK(cost >= 0), duration_minutes INT NOT NULL DEFAULT 30, active BOOLEAN NOT NULL DEFAULT TRUE);
ALTER TABLE treatment ADD CONSTRAINT treatment_service_fk FOREIGN KEY (service_id) REFERENCES service(id);
CREATE TABLE appointment (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL REFERENCES patient(id), provider_id BIGINT REFERENCES app_user(id), starts_at TIMESTAMPTZ NOT NULL, ends_at TIMESTAMPTZ NOT NULL, status VARCHAR(24) NOT NULL DEFAULT 'SCHEDULED', reason TEXT, reminder_email_at TIMESTAMPTZ, reminder_whatsapp_at TIMESTAMPTZ, CHECK(ends_at > starts_at));
CREATE INDEX appointment_starts_idx ON appointment(starts_at);
CREATE TABLE appointment_reminder (id BIGSERIAL PRIMARY KEY, appointment_id BIGINT NOT NULL REFERENCES appointment(id), channel VARCHAR(20) NOT NULL, scheduled_at TIMESTAMPTZ NOT NULL, sent_at TIMESTAMPTZ, status VARCHAR(24) NOT NULL DEFAULT 'PENDING');
CREATE TABLE quote (id BIGSERIAL PRIMARY KEY, patient_id BIGINT NOT NULL REFERENCES patient(id), created_by BIGINT REFERENCES app_user(id), status VARCHAR(24) NOT NULL DEFAULT 'DRAFT', valid_until DATE, notes TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE quote_item (id BIGSERIAL PRIMARY KEY, quote_id BIGINT NOT NULL REFERENCES quote(id) ON DELETE CASCADE, service_id BIGINT REFERENCES service(id), description VARCHAR(200) NOT NULL, quantity NUMERIC(8,2) NOT NULL CHECK(quantity > 0), unit_price NUMERIC(12,2) NOT NULL CHECK(unit_price >= 0));
