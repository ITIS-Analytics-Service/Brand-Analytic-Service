create table if not exists collection_jobs(
    id uuid primary key,
    brand_id uuid not null,

    trigger_type varchar(30) not null,
    status varchar(30) not null,

    requested_since timestamptz not null,
    requested_until timestamptz not null,
    created_at timestamptz not null default current_timestamp,
    started_at timestamptz,
    finished_at timestamptz,

    error_message text,

    constraint fk_collection_job_brand
        foreign key (brand_id) references brands(id)
        on delete cascade,

    constraint chk_collection_jobs_period
        check(requested_since < requested_until),

    constraint chk_collection_jobs_trigger
        check(trigger_type in ('MANUAL', 'SCHEDULED')),

    constraint chk_collection_jobs_status
        check(status in (
              'PENDING',
              'RUNNING',
              'COMPLETED',
              'PARTIALLY_COMPLETED',
              'FAILED'
        ))
);

create index idx_collection_jobs_brand_created
    on collection_jobs(brand_id, created_at DESC);

create unique index idx_collection_jobs_active_brand
    on collection_jobs(brand_id)
    where status in ('PENDING', 'RUNNING');


---
create table if not exists collection_job_sources(
    id uuid primary key,
    job_id uuid not null,
    source_code varchar(50) not null,

    status varchar(30) not null,

    started_at timestamptz,
    finished_at timestamptz,

    mentions_found integer not null check (mentions_found >= 0) default 0,
    error_message text,

    constraint fk_collection_job_sources_job
        foreign key (job_id) references collection_jobs(id)
        on delete cascade,

    constraint fk_collection_job_sources_source
        foreign key (source_code) references sources(code),

    constraint uq_collection_job_sources
        unique (job_id, source_code),

    constraint chk_collection_job_sources_status
        check (status in ('PENDING', 'RUNNING', 'COMPLETED', 'FAILED'))
);
