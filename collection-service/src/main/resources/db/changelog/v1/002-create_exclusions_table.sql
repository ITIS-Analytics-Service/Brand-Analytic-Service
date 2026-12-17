create table if not exists exclusions(
    id uuid primary key default gen_random_uuid(),
    brand_id uuid not null,
    exclusion_type varchar(20) not null,
    exclusion_value varchar(2048) not null,

    created_at timestamptz not null default current_timestamp,

    constraint fk_exclusions_brand foreign key(brand_id)
        references brands(id)
        on delete cascade,

    constraint uq_exclusions_brand_type_value
        unique (brand_id, exclusion_type, exclusion_value),

    constraint chk_exclusions_type
        check (exclusion_type in ('DOMAIN', 'URL_PREFIX', 'URL_EXACT'))
);