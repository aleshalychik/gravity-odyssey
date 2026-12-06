CREATE TABLE IF NOT EXISTS player (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
username           TEXT    NOT NULL UNIQUE,
credits            INTEGER NOT NULL DEFAULT 100 CHECK (credits >= 0),
xp                 INTEGER NOT NULL DEFAULT 0   CHECK (xp >= 0),
theme              TEXT    NOT NULL DEFAULT 'dark',
animations_enabled INTEGER NOT NULL DEFAULT 1   CHECK (animations_enabled IN (0, 1)),
created_at         TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS upgrade (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
code        TEXT    NOT NULL UNIQUE,
title       TEXT    NOT NULL,
description TEXT    NOT NULL,
cost        INTEGER NOT NULL CHECK (cost > 0),
max_level   INTEGER NOT NULL CHECK (max_level >= 1)
);

CREATE TABLE IF NOT EXISTS player_upgrade (
    player_id  INTEGER NOT NULL,
    upgrade_id INTEGER NOT NULL,
    level      INTEGER NOT NULL DEFAULT 1 CHECK (level >= 1),
    PRIMARY KEY (player_id, upgrade_id),
    FOREIGN KEY (player_id)  REFERENCES player(id)  ON DELETE CASCADE,
    FOREIGN KEY (upgrade_id) REFERENCES upgrade(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS game_run (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
player_id    INTEGER NOT NULL,
level_name   TEXT    NOT NULL,
difficulty   TEXT    NOT NULL,
score        INTEGER NOT NULL CHECK (score >= 0),
won          INTEGER NOT NULL CHECK (won IN (0, 1)),
shots_used   INTEGER NOT NULL CHECK (shots_used >= 0),
duration_sec REAL    NOT NULL CHECK (duration_sec >= 0),
played_at    TEXT    NOT NULL,
FOREIGN KEY (player_id) REFERENCES player(id) ON DELETE CASCADE
);

-- начальные улучшения, добавляются один раз при создании базы
INSERT OR IGNORE INTO upgrade (code, title, description, cost, max_level) VALUES
('SLING_POWER', 'Усиленная рогатка', 'Увеличивает силу запуска зонда (+25% за ур.)', 80, 3),
('SHIELD',      'Орбитальный щит',  'Сокращает время удержания орбиты (-1 сек за ур.)', 120, 2),
('UNLOCK_BH',   'Сингулярность',     'Открывает Чёрную дыру в Миссии 3', 150, 1),
('UNLOCK_ANTI', 'Антиматерия',       'Открывает Антигравитацию в Миссии 3', 200, 1);