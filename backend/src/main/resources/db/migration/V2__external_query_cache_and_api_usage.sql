create table if not exists external_query_cache (
    id bigserial primary key,
    provider varchar(40) not null,
    cache_key varchar(500) not null,
    response_json jsonb not null,
    response_hash varchar(64) not null,
    fetched_at timestamp with time zone not null,
    expires_at timestamp with time zone not null,
    last_used_at timestamp with time zone not null,
    schema_version integer not null,
    constraint uq_external_query_cache_provider_key unique (provider, cache_key)
);

create index if not exists idx_external_query_cache_provider_key
    on external_query_cache (provider, cache_key);

create index if not exists idx_external_query_cache_expires_at
    on external_query_cache (expires_at);

create table if not exists external_api_request_logs (
    id bigserial primary key,
    provider varchar(40) not null,
    endpoint varchar(80) not null,
    request_key varchar(1000) not null,
    requested_at timestamp with time zone not null
);

create index if not exists idx_external_api_request_logs_provider_requested_at
    on external_api_request_logs (provider, requested_at);
