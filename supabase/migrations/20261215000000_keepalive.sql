-- Keep-alive : l'offre gratuite de Supabase met un projet en pause après environ une semaine sans
-- activité. Une tâche planifiée (.github/workflows/supabase-keepalive.yml) appelle cette fonction
-- avec la clé publique pour que la base réponde à une vraie requête même quand personne ne joue.
-- Elle ne lit aucune table et ne révèle rien.

create function public.keepalive() returns timestamptz
    language sql stable
    set search_path = ''
as $$ select now() $$;

revoke all on function public.keepalive() from public;
grant execute on function public.keepalive() to anon, authenticated;
