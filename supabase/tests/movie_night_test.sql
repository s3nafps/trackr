-- Run as a local administrative role. No fixture data survives the test.
begin;
do $$
declare
  a uuid := gen_random_uuid();
  b uuid := gen_random_uuid();
  c uuid := gen_random_uuid();
  room uuid := gen_random_uuid();
begin
  insert into auth.users(id, email, raw_user_meta_data) values
    (a,'host@test.local','{}'), (b,'guest@test.local','{}'), (c,'outsider@test.local','{}');
  insert into public.friendships(requester_id, addressee_id, status) values(a,b,'accepted');
  insert into public.shared_lists(id, name, owner_id) values(room,'Weekend',a);
  insert into public.shared_list_members(list_id,user_id) values(room,b);
  insert into public.shared_list_items(list_id,source,external_id,media_type,title,added_by)
    values(room,'tmdb','1','tv','Series',a);
  set local role authenticated;
  perform set_config('request.jwt.claims', json_build_object('sub',a,'role','authenticated')::text,true);
  insert into public.watch_parties values(room,'tmdb','1',2000000000000);
  insert into public.night_votes values(room,'tmdb','1',a,true);
  insert into public.showcases(user_id,pins) values(a,array['tmdb:1']);
  insert into public.episode_reviews(source,external_id,episode,body) values('tmdb','1',1,'First episode');
  perform set_config('request.jwt.claims', json_build_object('sub',b,'role','authenticated')::text,true);
  if (select count(*) from public.showcases where user_id=a) <> 1
    or (select count(*) from public.episode_reviews where user_id=a) <> 1 then raise exception 'friend cannot read'; end if;
  insert into public.night_votes values(room,'tmdb','1',b,false);
  insert into public.night_votes values(room,'tmdb','1',b,true)
    on conflict(list_id,source,external_id,user_id) do update set picked=excluded.picked;
  if (select count(*) from public.night_votes where list_id=room and picked) <> 2 then raise exception 'missing match'; end if;
  update public.watch_parties set starts_ms=1 where list_id=room;
  if found then raise exception 'guest edited party'; end if;
  update public.night_votes set picked=false where user_id=a;
  if found then raise exception 'guest edited host vote'; end if;
  delete from public.episode_reviews where user_id=a;
  if found then raise exception 'guest deleted review'; end if;
  perform set_config('request.jwt.claims', json_build_object('sub',c,'role','authenticated')::text,true);
  if exists(select from public.night_votes where list_id=room) or exists(select from public.watch_parties where list_id=room)
     or exists(select from public.episode_reviews where user_id=a) or exists(select from public.showcases where user_id=a)
     then raise exception 'outsider saw private data'; end if;
  begin
    insert into public.night_votes values(room,'tmdb','1',a,false);
    raise exception 'outsider voted';
  exception when insufficient_privilege then null; end;
  perform set_config('request.jwt.claims', json_build_object('sub',a,'role','authenticated')::text,true);
  delete from public.shared_list_members where list_id=room and user_id=b;
  if exists(select from public.night_votes where user_id=b) then raise exception 'stale ballot'; end if;
end $$;
rollback;
