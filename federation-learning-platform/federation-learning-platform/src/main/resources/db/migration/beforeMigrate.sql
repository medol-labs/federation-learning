-- V20261215_04 updates this projection before Hibernate runs on an empty database.
-- Keep the released migration checksum intact. Hibernate adds the remaining fields.
create table if not exists training_round_progress (
    training_job_id uuid not null,
    round_id uuid not null,
    state varchar(255),
    failed_at timestamp(6),
    failure_reason text,
    blocked_reason text,
    primary key (training_job_id, round_id)
);
