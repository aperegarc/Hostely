-- Phase 2: catalog + business profiles. Geometry uses SRID 4326.
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE establishment_types (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(64)  NOT NULL UNIQUE,
    name        VARCHAR(120) NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE categories (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(64)  NOT NULL UNIQUE,
    name        VARCHAR(120) NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE hostelries (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID NOT NULL UNIQUE REFERENCES users (id),
    trade_name              VARCHAR(200) NOT NULL,
    legal_name              VARCHAR(200),
    tax_id                  VARCHAR(32),
    establishment_type_id   UUID NOT NULL REFERENCES establishment_types (id),
    location                geometry(Point, 4326) NOT NULL,
    address                 VARCHAR(300),
    city                    VARCHAR(120) NOT NULL,
    province                VARCHAR(120) NOT NULL,
    contact_name            VARCHAR(200) NOT NULL,
    phone                   VARCHAR(40)  NOT NULL,
    email                   VARCHAR(320) NOT NULL,
    status                  VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT hostelries_status_check CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

CREATE INDEX idx_hostelries_location ON hostelries USING GIST (location);
CREATE INDEX idx_hostelries_type ON hostelries (establishment_type_id);

CREATE TABLE distributors (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                     UUID NOT NULL UNIQUE REFERENCES users (id),
    company_name                VARCHAR(200) NOT NULL,
    tax_id                      VARCHAR(32),
    contact_name                VARCHAR(200) NOT NULL,
    phone                       VARCHAR(40)  NOT NULL,
    email                       VARCHAR(320) NOT NULL,
    address                     VARCHAR(300),
    city                        VARCHAR(120),
    province                    VARCHAR(120),
    accepting_opportunities     BOOLEAN      NOT NULL DEFAULT TRUE,
    status                      VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_at                  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT distributors_status_check CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

CREATE TABLE distributor_categories (
    distributor_id UUID NOT NULL REFERENCES distributors (id) ON DELETE CASCADE,
    category_id    UUID NOT NULL REFERENCES categories (id),
    PRIMARY KEY (distributor_id, category_id)
);

CREATE TABLE distributor_establishment_types (
    distributor_id          UUID NOT NULL REFERENCES distributors (id) ON DELETE CASCADE,
    establishment_type_id   UUID NOT NULL REFERENCES establishment_types (id),
    PRIMARY KEY (distributor_id, establishment_type_id)
);

CREATE TABLE products (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    distributor_id  UUID NOT NULL REFERENCES distributors (id) ON DELETE CASCADE,
    category_id     UUID NOT NULL REFERENCES categories (id),
    name            VARCHAR(200) NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

INSERT INTO establishment_types (code, name) VALUES
    ('RESTAURANTE', 'Restaurante'),
    ('BAR', 'Bar'),
    ('CAFETERIA', 'Cafetería'),
    ('HOTEL', 'Hotel'),
    ('HOSTAL', 'Hostal / pensión'),
    ('PUB', 'Pub'),
    ('DISCOTECA', 'Discoteca'),
    ('CATERING', 'Catering'),
    ('COMIDA_RAPIDA', 'Comida rápida'),
    ('PASTELERIA', 'Pastelería');

INSERT INTO categories (code, name) VALUES
    ('BEBIDAS', 'Bebidas'),
    ('ALIMENTACION', 'Alimentación'),
    ('FRESCOS', 'Frescos'),
    ('CONGELADOS', 'Congelados'),
    ('CAFES_INFUSIONES', 'Cafés e infusiones'),
    ('LIMPIEZA', 'Limpieza'),
    ('EQUIPAMIENTO', 'Equipamiento'),
    ('VAJILLA', 'Vajilla y menaje'),
    ('ENVASES', 'Envases y desechables'),
    ('UNIFORMES', 'Uniformes');
