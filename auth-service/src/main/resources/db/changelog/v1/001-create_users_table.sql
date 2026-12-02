create table if not exists users(
    id uuid primary key,
    username varchar(100) not null,
    email varchar(255) not null unique,
    password varchar not null,
    user_role varchar(40) not null
);

create index user_email_idx on users(email);