CREATE TABLE IF NOT EXISTS usuarios (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  nombre        TEXT    NOT NULL,
  email         TEXT    NOT NULL UNIQUE,
  password_hash TEXT    NOT NULL,
  rol           TEXT    NOT NULL DEFAULT 'ESTUDIANTE'
                CHECK (rol IN ('ESTUDIANTE','PROFESOR','COORDINADOR','ADMINISTRADOR')),
  reset_hash    TEXT,
  reset_expira  INTEGER,
  creado        INTEGER NOT NULL,
  actualizado   INTEGER NOT NULL
);
