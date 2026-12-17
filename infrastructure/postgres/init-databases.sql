select 'CREATE DATABASE collection_service_db'
    where not exists (
    select 1
    from pg_database
    where datname = 'collection_service_db'
)
    \gexec

select 'CREATE DATABASE processing_service_db'
    where not exists (
    select 1
    from pg_database
    where datname = 'processing_service_db'
)
    \gexec
