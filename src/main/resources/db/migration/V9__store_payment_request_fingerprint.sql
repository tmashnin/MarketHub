ALTER TABLE payments ADD COLUMN request_fingerprint varchar(64);
UPDATE payments SET request_fingerprint = repeat('0', 64) WHERE request_fingerprint IS NULL;
ALTER TABLE payments ALTER COLUMN request_fingerprint SET NOT NULL;
