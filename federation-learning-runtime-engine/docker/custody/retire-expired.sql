-- Run periodically as the aggregation engine maintenance role. Keep tombstones.
WITH expired AS (
    UPDATE custody_session SET retired_at=now()
    WHERE expires_at <= now() AND retired_at IS NULL RETURNING job_id,id
)
INSERT INTO custody_audit(job_id,session_id,actor,operation)
SELECT job_id,id,'custody-maintenance','expire-round' FROM expired;
