create table fl_participant_aggregate (
    model_id uuid not null,
    runtime_id uuid not null,
    file_id uuid not null,
    artifact_uri text not null,
    digest varchar(128) not null,
    primary key (model_id, runtime_id)
);
