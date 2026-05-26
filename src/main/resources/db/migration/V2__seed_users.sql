-- Seed default users
-- password for all: Password123! (bcrypt encoded)
INSERT INTO users (name, email, password, role, leave_quota) VALUES
('Admin Manager', 'manager@company.com', '$2a$10$W97YfEQtiMeV8EKxgPmMj.vQjqURDGcZi3.smXcCb.A6DA9rl3KKG', 'MANAGER', 12),
('Budi Santoso',  'budi@company.com',    '$2a$10$W97YfEQtiMeV8EKxgPmMj.vQjqURDGcZi3.smXcCb.A6DA9rl3KKG', 'EMPLOYEE', 12),
('Sari Dewi',     'sari@company.com',    '$2a$10$W97YfEQtiMeV8EKxgPmMj.vQjqURDGcZi3.smXcCb.A6DA9rl3KKG', 'EMPLOYEE', 12)
ON CONFLICT (email) DO NOTHING;
