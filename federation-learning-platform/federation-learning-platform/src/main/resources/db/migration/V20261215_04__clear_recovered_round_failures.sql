-- Selection retries reuse the same round. Do not rewrite failed rounds or event history.
update training_round_progress
set failure_reason = null, failed_at = null, blocked_reason = null
where state in ('ParticipantsSelected', 'Running', 'EvaluatingGlobalModel', 'Completed')
  and (failed_at is not null or failure_reason is not null);
