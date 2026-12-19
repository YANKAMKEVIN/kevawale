-- Keep-alive : un simple « select now() » ne compte pas comme activité pour Supabase (avis de pause
-- reçu sur l'autre projet de Kevin malgré des appels réussis). La fonction écrit maintenant une
-- ligne dans un petit tableau dédié. Elle ne renvoie que l'heure.

create table if not exists public.keepalive_ping (
    id int primary key check (id = 1),
    pinged_at timestamptz not null default now(),
    pings bigint not null default 0
);
alter table public.keepalive_ping enable row level security;
revoke all on table public.keepalive_ping from anon, authenticated;

create or replace function public.keepalive() returns timestamptz
    language plpgsql volatile security definer
    set search_path = ''
as $$
declare
    stamp timestamptz;
begin
    insert into public.keepalive_ping as k (id, pinged_at, pings) values (1, now(), 1)
    on conflict (id) do update set pinged_at = now(), pings = k.pings + 1
    returning pinged_at into stamp;
    return stamp;
end
$$;

revoke all on function public.keepalive() from public;
grant execute on function public.keepalive() to anon, authenticated;
