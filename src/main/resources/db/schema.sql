-- Esquema de base de datos SQLite para el sistema de gestión del gimnasio.
-- No hace falta correr esto a mano: la aplicación lo ejecuta sola la
-- primera vez que abre y no encuentra el archivo de la base.

CREATE TABLE IF NOT EXISTS planes (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre         VARCHAR(100) NOT NULL,
    precio         NUMERIC(10, 2) NOT NULL,
    duracion_dias  INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS socios (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre       VARCHAR(100) NOT NULL,
    apellido     VARCHAR(100) NOT NULL,
    dni          VARCHAR(20) UNIQUE,
    telefono     VARCHAR(30),
    email        VARCHAR(120),
    fecha_alta   TEXT NOT NULL DEFAULT (CURRENT_DATE),
    plan_id      INTEGER REFERENCES planes(id),
    estado       VARCHAR(20) NOT NULL DEFAULT 'activo'
);

-- plan_id: el plan bajo el que se hizo ESTE pago puntual (no necesariamente
-- el plan actual del socio, si después cambió) — así el historial no pierde
-- de vista con qué plan se cobró cada cuota, aunque el socio cambie de plan
-- más adelante. Puede quedar NULL en pagos viejos de antes de este campo.
CREATE TABLE IF NOT EXISTS pagos (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    socio_id           INTEGER NOT NULL REFERENCES socios(id) ON DELETE CASCADE,
    fecha_pago         TEXT NOT NULL DEFAULT (CURRENT_DATE),
    monto              NUMERIC(10, 2) NOT NULL,
    fecha_vencimiento  TEXT NOT NULL,
    metodo_pago        VARCHAR(30),
    plan_id            INTEGER REFERENCES planes(id)
);

CREATE INDEX IF NOT EXISTS idx_pagos_socio_id ON pagos(socio_id);
CREATE INDEX IF NOT EXISTS idx_socios_dni ON socios(dni);

-- Contraseña del dueño para las secciones reservadas (Dashboard, Reportes).
-- Una sola fila (id = 1): nunca se guarda la contraseña en texto plano,
-- solo su hash SHA-256 junto con la sal con la que se calculó. Se crea
-- vacía; la contraseña se elige desde la propia app la primera vez que se
-- intenta abrir una de esas secciones.
CREATE TABLE IF NOT EXISTS credencial_dueno (
    id    INTEGER PRIMARY KEY CHECK (id = 1),
    hash  VARCHAR(64) NOT NULL,
    sal   VARCHAR(32) NOT NULL
);

-- Planes de ejemplo para poder probar el sistema apenas se instala.
-- Se pueden editar o borrar desde la propia aplicación más adelante.
INSERT INTO planes (nombre, precio, duracion_dias) VALUES
    ('Mensual normal', 100000.00, 30),
    ('Mensual con entrenador', 150000.00, 30);
