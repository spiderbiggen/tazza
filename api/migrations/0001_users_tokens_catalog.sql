-- Users and per-device API tokens. Tokens are stored as SHA-256 hashes only.
create table app_user (
    id            uuid primary key,
    username      text not null,
    password_hash text not null,
    role          text not null default 'user' check (role in ('admin', 'user')),
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now(),
    deleted_at    timestamptz
);
create unique index app_user_username_key on app_user (lower(username)) where deleted_at is null;

-- Personal table: carries owner_id. Revocation is a soft delete.
create table api_token (
    id           uuid primary key,
    owner_id     uuid not null references app_user (id),
    name         text not null,
    token_hash   bytea not null unique,
    last_used_at timestamptz,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now(),
    deleted_at   timestamptz
);
create index api_token_owner_id_idx on api_token (owner_id);

-- Shared catalog tables: carry created_by.
create table roaster (
    id         uuid primary key,
    name       text not null,
    country    text,
    website    text,
    created_by uuid not null references app_user (id),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz
);

create table bean (
    id            uuid primary key,
    roaster_id    uuid references roaster (id),
    name          text not null,
    origin        text,
    process       text,
    variety       text,
    roast_level   text,
    flavor_notes  text[] not null default '{}',
    is_blend      boolean not null default false,
    barcode       text,
    created_by    uuid not null references app_user (id),
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now(),
    deleted_at    timestamptz
);
create index bean_barcode_idx on bean (barcode) where barcode is not null;
create index bean_roaster_id_idx on bean (roaster_id);
