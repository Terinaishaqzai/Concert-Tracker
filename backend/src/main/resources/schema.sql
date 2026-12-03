-- Concert Tracker database: creates the concerts table and fills it with sample data.
-- Runs every time the server starts, so the sample data is always fresh.
-- price_range is NULL when the ticket seller has not posted a price yet.

DROP TABLE IF EXISTS concerts;

CREATE TABLE concerts (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT NOT NULL,
    genre       TEXT NOT NULL,
    venue       TEXT NOT NULL,
    city        TEXT NOT NULL,
    zip_code    TEXT NOT NULL,
    date        TEXT NOT NULL,
    price_range TEXT,
    seat_rating TEXT NOT NULL,
    ticket_url  TEXT NOT NULL
);

INSERT INTO concerts (name, genre, venue, city,zip_code, date, price_range, seat_rating, ticket_url) VALUES
    ('Cool Concert',   'Pop',     'President''s Mall',    'Gopher Hills, VA', '22308',  '2026-10-31', '$80-500',  'Great',   'https://www.ticketmaster.com'),
    ('Concert 1',      'Rock',    'MSG',                  'New York, NY',     '10001',  '2026-11-26', '$10-100',  'Average', 'https://www.ticketmaster.com'),
    ('Boring Concert', 'Jazz',    'Center of the smARTs', 'Figly, VA',        '23904',  '2026-11-26', '$10-40',   'Average', 'https://www.seatgeek.com'),
    ('Concert 2',      'Country', 'Staples Center',       'Los Angeles, CA',  '90015',  '2026-11-27',  NULL,       'Great',   'https://www.stubhub.com'),
    ('Drake Live',     'Hip-Hop', 'Capital One Arena',    'Washington, DC',   '20004',  '2026-12-05', '$120-450', 'Great',   'https://www.ticketmaster.com'),
    ('Fancy Concert',  'Classical','High Life Orchards',  'Hopsfield, VA',    '22180',  '2026-12-12', '$800',     'Great',   'https://www.stubhub.com'),
    ('Harry Styles',   'Pop',     'Jiffy Lube Live',      'Bristow, VA',      '20136',  '2027-01-16', '$95-300',  'Average', 'https://www.ticketmaster.com'),
    ('Pop Night Live',     'Pop',       'EagleBank Arena',      'Fairfax, VA',     '22030', '2027-02-13', '$45-150',  'Great',   'https://www.ticketmaster.com'),
    ('Summer Pop Fest',    'Pop',       'Merriweather Post',    'Columbia, MD',    '21044', '2027-06-19', NULL,       'Average', 'https://www.livenation.com'),
    ('Hip-Hop All Stars',  'Hip-Hop',   'The Anthem',           'Washington, DC',  '20024', '2027-03-06', '$60-200',  'Great',   'https://www.ticketmaster.com'),
    ('Symphony Under the Stars', 'Classical', 'Wolf Trap',     'Vienna, VA',      '22182', '2027-05-22', '$30-90',   'Great',   'https://www.wolftrap.org');

-- Saved AI questions and answers (kept across restarts, so no DROP here)
CREATE TABLE IF NOT EXISTS ai_history (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    concert_id INTEGER NOT NULL,
    question   TEXT NOT NULL,
    answer     TEXT NOT NULL
);

-- Saved history of recently looked up concerts
CREATE TABLE IF NOT EXISTS history (
    id              INTEGER PRIMARY KEY,
    name            TEXT NOT NULL,
    date_access     TEXT NOT NULL
);
