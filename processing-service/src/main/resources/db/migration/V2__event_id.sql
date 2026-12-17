ALTER TABLE mentions ADD COLUMN event_id UUID;
CREATE UNIQUE INDEX uq_mentions_event_id ON mentions (event_id)
    WHERE event_id IS NOT NULL;
