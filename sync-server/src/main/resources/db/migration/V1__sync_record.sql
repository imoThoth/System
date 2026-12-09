-- One row per (type, id): the most recent version any device sent.
-- seq is the position in the log that pulls count from; it changes every time a row is replaced.
CREATE TABLE sync_record (
                             seq            BIGSERIAL PRIMARY KEY,
                             type           TEXT    NOT NULL,
                             id             TEXT    NOT NULL,
                             schema_version INTEGER NOT NULL,
                             payload        JSONB   NOT NULL,
                             updated_at     BIGINT  NOT NULL,
                             device_id      TEXT    NOT NULL,
                             deleted        BOOLEAN NOT NULL,
                             CONSTRAINT sync_record_type_id UNIQUE (type, id)
);