create table if not exists accepted_round_plan (
    execution_plan_id uuid primary key,
    payload text not null
);
