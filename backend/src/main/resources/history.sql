-- Concert Tracker history database: saves "bought" concerts.
-- Runs once

--DROP TABLE IF EXISTS history;

CREATE TABLE IF NOT EXISTS history (
    name            TEXT NOT NULL,
    date_entered    TEXT NOT NULL,
);

--INSERT INTO history (name, date_entered) VALUES
--    ('Cool Concert', '2026-10-31');
