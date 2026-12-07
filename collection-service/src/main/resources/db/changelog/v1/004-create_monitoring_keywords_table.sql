create table if not exists monitoring_keywords(
    id uuid primary key,
    config_id uuid not null,
    match_type varchar(20) not null,
    keyword_value varchar(100) not null,
    created_at timestamptz not null,

    constraint fk_monitoring_keywords_config
        foreign key (config_id) references monitoring_configs(id)
        on delete cascade,

    constraint uq_monitoring_keywords_config_value
        unique (config_id, keyword_value),

    constraint chk_monitoring_keywords_match_type
        check (match_type in ('WORD', 'PHRASE'))
);