-- Nominations are ordinary shared list items. Removing an item or member also removes their ballots.
create table public.night_votes (
  list_id uuid not null,
  source text not null,
  external_id text not null,
  user_id uuid not null default auth.uid(),
  picked boolean not null,
  primary key (list_id, source, external_id, user_id),
  foreign key (list_id, source, external_id) references public.shared_list_items on delete cascade,
  foreign key (list_id, user_id) references public.shared_list_members on delete cascade
);
create index night_votes_member on public.night_votes(list_id, user_id);

create table public.watch_parties (
  list_id uuid primary key,
  source text not null,
  external_id text not null,
  starts_ms bigint not null check (starts_ms > 0),
  foreign key (list_id, source, external_id) references public.shared_list_items on delete cascade
);

-- The body is fetched only inside the dedicated episode thread, never in activity or notification previews.
create table public.episode_reviews (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references public.profiles on delete cascade,
  source text not null check (source in ('tmdb','anilist')),
  external_id text not null check (length(external_id) between 1 and 40),
  episode integer not null check (episode > 0),
  body text not null check (length(btrim(body)) between 1 and 800),
  created_at timestamptz not null default now()
);
create index episode_reviews_thread on public.episode_reviews(source, external_id, episode, created_at);
create index episode_reviews_author on public.episode_reviews(user_id);

-- Only store references. Artwork and titles are resolved against the caller's visible library.
create table public.showcases (
  user_id uuid primary key default auth.uid() references public.profiles on delete cascade,
  pins text[] not null default '{}' check (cardinality(pins) <= 4 and octet_length(pins::text) <= 512),
  banner text check (length(banner) <= 120)
);

alter table public.night_votes enable row level security;
alter table public.watch_parties enable row level security;
alter table public.episode_reviews enable row level security;
alter table public.showcases enable row level security;

revoke all on public.night_votes, public.watch_parties, public.episode_reviews, public.showcases from anon, public, authenticated;
grant select,insert,update,delete on public.night_votes, public.watch_parties, public.showcases to authenticated;
grant select,delete on public.episode_reviews to authenticated;
grant insert(source, external_id, episode, body) on public.episode_reviews to authenticated;

create policy read_ballots on public.night_votes for select to authenticated using (public.is_list_member(list_id));
create policy own_ballots on public.night_votes for all to authenticated
  using (user_id = (select auth.uid()) and public.is_list_member(list_id))
  with check (user_id = (select auth.uid()) and public.is_list_member(list_id));
create policy see_party on public.watch_parties for select to authenticated using (public.is_list_member(list_id));
create policy host_party on public.watch_parties for all to authenticated
  using (exists (select from public.shared_lists l where l.id = list_id and l.owner_id = (select auth.uid())))
  with check (exists (select from public.shared_lists l where l.id = list_id and l.owner_id = (select auth.uid())));
create policy read_reviews on public.episode_reviews for select to authenticated
  using (user_id = (select auth.uid()) or public.are_friends((select auth.uid()), user_id));
create policy own_reviews on public.episode_reviews for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
create policy read_showcases on public.showcases for select to authenticated
  using (user_id = (select auth.uid()) or public.are_friends((select auth.uid()), user_id));
create policy own_showcase on public.showcases for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
