do $$
begin
    if to_regclass('public.movies') is not null then
        alter table movies drop constraint if exists movies_source_check;
        alter table movies add constraint movies_source_check
            check (source in ('MOVIELENS', 'TMDB', 'POISK_KINO'));

        alter table movies add column if not exists countries varchar(1000);
        alter table movies add column if not exists movie_length integer;
        alter table movies add column if not exists age_rating integer;
        alter table movies add column if not exists type varchar(80);
        alter table movies add column if not exists votes bigint;
        alter table movies add column if not exists alternative_title varchar(500);
        alter table movies add column if not exists last_synced_at timestamp with time zone;
    end if;
end $$;

create table if not exists external_movie_cache (
    id bigserial primary key,
    provider varchar(40) not null,
    provider_movie_id bigint not null,
    response_json jsonb not null,
    response_hash varchar(64) not null,
    fetched_at timestamp with time zone not null,
    expires_at timestamp with time zone not null,
    last_used_at timestamp with time zone not null,
    schema_version integer not null,
    constraint uq_external_movie_cache_provider_movie unique (provider, provider_movie_id)
);

create index if not exists idx_external_movie_cache_provider_movie
    on external_movie_cache (provider, provider_movie_id);

create index if not exists idx_external_movie_cache_expires_at
    on external_movie_cache (expires_at);
