-- Flyway also runs before Hibernate creates the tables on a fresh deployment.
DO $$
DECLARE
    old_key text;
BEGIN
    IF to_regclass('training_participant_eligibility') IS NULL THEN
        RETURN;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM pg_attribute WHERE attrelid = 'training_participant_eligibility'::regclass
        AND attname = 'eligibility_id' AND NOT attisdropped
    ) THEN
        ALTER TABLE training_participant_eligibility ADD COLUMN eligibility_id uuid;
        UPDATE training_participant_eligibility SET eligibility_id = training_job_id;
        SELECT conname INTO old_key FROM pg_constraint
            WHERE conrelid = 'training_participant_eligibility'::regclass AND contype = 'p';
        EXECUTE format('ALTER TABLE training_participant_eligibility DROP CONSTRAINT %I', old_key);
        ALTER TABLE training_participant_eligibility ADD PRIMARY KEY (eligibility_id);
    END IF;
    CREATE INDEX IF NOT EXISTS idx_participant_eligibility_job ON training_participant_eligibility (training_job_id);
END $$;
