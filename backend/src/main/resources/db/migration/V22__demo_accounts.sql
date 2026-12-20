-- Cuentas con negocios ficticios. Solo se cruzan entre ellas: un negocio real nunca ve uno inventado, ni al revés.
ALTER TABLE users ADD COLUMN demo BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE users SET demo = TRUE WHERE email LIKE '%@hostely.test' OR email LIKE '%@sim.hostely.test';
