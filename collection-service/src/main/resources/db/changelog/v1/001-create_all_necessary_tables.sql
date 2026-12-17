create table if not exists brands(
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null,
    username varchar(100) not null,
    created_at timestamptz not null default current_timestamp,
    updated_at timestamptz not null default current_timestamp
);

create index idx_brands_user_id on brands(user_id);

create table if not exists monitoring_configs(
    id uuid primary key default gen_random_uuid(),
    brand_id uuid not null unique,
    interval_minutes integer,
    monitoring_active boolean not null default true,
    last_covered_until timestamptz,
    next_run_at timestamptz,
    monitoring_started_at timestamptz not null default current_timestamp,
    created_at timestamptz not null default current_timestamp,
    updated_at timestamptz not null default current_timestamp,

    constraint fk_monitoring_configs_brand
        foreign key (brand_id) references brands(id)
        on delete cascade,

    constraint chk_monitoring_configs_interval
        check (interval_minutes is null
              or interval_minutes between 5 and 1440
        )
);

create index idx_monitoring_configs_next_run_at
    on monitoring_configs(next_run_at) where monitoring_active = true;


create table if not exists sources(
    code varchar(50) primary key,
    name varchar(100) not null,
    source_type varchar(50) not null,
    enabled boolean not null default true,
    description text
);

create table monitoring_config_sources(
    config_id uuid not null,
    source_code varchar(50) not null,

    primary key (config_id, source_code),

    constraint fk_monitoring_config_sources_config foreign key (config_id)
                                      references monitoring_configs(id)
                                      on delete cascade,

    constraint fk_monitoring_config_sources_source foreign key (source_code)
                                      references sources(code)
);