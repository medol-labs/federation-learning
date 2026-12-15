create table if not exists round_progress_fact (
    id uuid primary key,
    round_id uuid not null,
    outcome varchar(32) not null,
    reason text
);
create index if not exists idx_round_progress_fact_round on round_progress_fact (round_id);
