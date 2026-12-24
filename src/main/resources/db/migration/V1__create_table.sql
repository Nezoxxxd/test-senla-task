CREATE TABLE rates_journal
(
    id         UUID           NOT NULL,
    symbol     VARCHAR(20)    NOT NULL,
    price      NUMERIC(19, 8) NOT NULL,
    fetched_at TIMESTAMPTZ    NOT NULL,

    CONSTRAINT pk_rates_journal PRIMARY KEY (id)
);

CREATE INDEX idx_rates_journal_symbol_fetched_at ON rates_journal (symbol, fetched_at DESC);