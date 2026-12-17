-- Hibernate creates the enum check on new tables, but does not expand it on update.
do $$
begin
    if exists (
        select 1 from pg_constraint
        where conrelid = to_regclass('training_job_dashboard')
          and conname = 'training_job_dashboard_state_check' and contype = 'c'
    ) then
        alter table training_job_dashboard drop constraint training_job_dashboard_state_check;
        alter table training_job_dashboard add constraint training_job_dashboard_state_check
            check (state in ('Draft', 'Submitted', 'Running', 'Paused', 'Canceled', 'Completed', 'Failed'));
    end if;
end $$;
