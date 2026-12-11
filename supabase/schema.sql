create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    display_name text not null default 'Игрок'
        check (char_length(display_name) between 2 and 24),
    avatar_phone_id text not null default ''
        check (avatar_phone_id = '' or avatar_phone_id ~ '^[A-Za-z0-9]+$'),
    game jsonb not null default '{}'::jsonb
        check (jsonb_typeof(game) = 'object'),
    created_at timestamptz not null default now()
);

create table if not exists public.private_emails (
    user_id uuid primary key references auth.users(id) on delete cascade,
    email_lower text not null unique
);

create table if not exists public.friendships (
    user_id uuid not null references auth.users(id) on delete cascade,
    friend_id uuid not null references auth.users(id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (user_id, friend_id),
    check (user_id <> friend_id)
);

create table if not exists public.friend_requests (
    from_uid uuid not null references auth.users(id) on delete cascade,
    to_uid uuid not null references auth.users(id) on delete cascade,
    display_name text not null,
    created_at timestamptz not null default now(),
    primary key (from_uid, to_uid),
    check (from_uid <> to_uid)
);

create table if not exists public.trades (
    id uuid primary key default gen_random_uuid(),
    from_uid uuid not null references auth.users(id) on delete cascade,
    to_uid uuid not null references auth.users(id) on delete cascade,
    from_name text not null,
    offered_phones jsonb not null,
    requested_phones jsonb not null,
    requested_coins integer not null default 0 check (requested_coins between 0 and 1000000),
    status text not null default 'open' check (status in ('open', 'accepted', 'closed')),
    created_at timestamptz not null default now(),
    check (from_uid <> to_uid),
    check (jsonb_typeof(offered_phones) = 'object'),
    check (jsonb_typeof(requested_phones) = 'object')
);

alter table public.profiles enable row level security;
alter table public.private_emails enable row level security;
alter table public.friendships enable row level security;
alter table public.friend_requests enable row level security;
alter table public.trades enable row level security;

revoke all on public.profiles, public.private_emails, public.friendships,
    public.friend_requests, public.trades from anon, authenticated;

grant select on public.profiles, public.friendships, public.friend_requests, public.trades
    to authenticated;
grant update (game) on public.profiles to authenticated;

drop policy if exists profiles_read on public.profiles;
create policy profiles_read on public.profiles
    for select to authenticated
    using (
        id = auth.uid()
        or exists (
            select 1
            from public.friendships f
            where f.user_id = auth.uid() and f.friend_id = profiles.id
        )
    );

drop policy if exists profiles_update_own_game on public.profiles;
create policy profiles_update_own_game on public.profiles
    for update to authenticated
    using (id = auth.uid())
    with check (id = auth.uid());

drop policy if exists friendships_read_own on public.friendships;
create policy friendships_read_own on public.friendships
    for select to authenticated
    using (user_id = auth.uid());

drop policy if exists friend_requests_read_recipient on public.friend_requests;
create policy friend_requests_read_recipient on public.friend_requests
    for select to authenticated
    using (to_uid = auth.uid());

drop policy if exists trades_read_participant on public.trades;
create policy trades_read_participant on public.trades
    for select to authenticated
    using (from_uid = auth.uid() or to_uid = auth.uid());

create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_name text;
begin
    v_name := coalesce(
        nullif(btrim(new.raw_user_meta_data ->> 'display_name'), ''),
        nullif(split_part(coalesce(new.email, ''), '@', 1), ''),
        'Игрок'
    );
    v_name := left(v_name, 24);
    if char_length(v_name) < 2 then
        v_name := 'Игрок';
    end if;
    insert into public.profiles (id, display_name)
    values (new.id, v_name)
    on conflict (id) do nothing;

    if new.email is not null then
        insert into public.private_emails (user_id, email_lower)
        values (new.id, lower(btrim(new.email)))
        on conflict (user_id) do update set email_lower = excluded.email_lower;
    end if;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_auth_user();

create or replace function public.handle_auth_email_update()
returns trigger
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
begin
    if new.email is not null then
        insert into public.private_emails (user_id, email_lower)
        values (new.id, lower(btrim(new.email)))
        on conflict (user_id) do update set email_lower = excluded.email_lower;
    end if;
    return new;
end;
$$;

drop trigger if exists on_auth_user_email_updated on auth.users;
create trigger on_auth_user_email_updated
    after update of email on auth.users
    for each row execute function public.handle_auth_email_update();

create or replace function public.ensure_profile()
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_email text := auth.jwt() ->> 'email';
    v_name text;
begin
    if v_uid is null then
        raise exception 'Войди в аккаунт.' using errcode = '28000';
    end if;
    v_name := coalesce(
        nullif(auth.jwt() -> 'user_metadata' ->> 'display_name', ''),
        nullif(split_part(coalesce(v_email, ''), '@', 1), ''),
        'Игрок'
    );
    v_name := left(v_name, 24);
    if char_length(v_name) < 2 then
        v_name := 'Игрок';
    end if;
    insert into public.profiles (id, display_name)
    values (v_uid, v_name)
    on conflict (id) do nothing;
    if v_email is not null then
        insert into public.private_emails (user_id, email_lower)
        values (v_uid, lower(btrim(v_email)))
        on conflict (user_id) do update set email_lower = excluded.email_lower;
    end if;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.validate_phone_counts(p_counts jsonb)
returns void
language plpgsql
immutable
set search_path = public, pg_temp
as $$
declare
    v_item record;
    v_amount numeric;
begin
    if jsonb_typeof(p_counts) is distinct from 'object' then
        raise exception 'Некорректный список телефонов.';
    end if;
    if (select count(*) from jsonb_object_keys(p_counts)) > 10 then
        raise exception 'В одном предложении можно передать не более 10 моделей.';
    end if;

    for v_item in select key, value from jsonb_each(p_counts) loop
        if v_item.key !~ '^[A-Za-z0-9]+$' or jsonb_typeof(v_item.value) <> 'number' then
            raise exception 'Некорректное количество телефонов.';
        end if;
        v_amount := (v_item.value #>> '{}')::numeric;
        if v_amount <> trunc(v_amount) or v_amount < 1 or v_amount > 10 then
            raise exception 'Некорректное количество телефонов.';
        end if;
        if v_item.key = any (array[
            'redminote10promaxarchive', 'redminote9promaxarchive', 'redmik20proarchive',
            'redmik30proarchive', 'redmik40gamingarchive', 'redmik50gamingarchive',
            'redmik60proarchive', 'pocof1archive', 'pocox3proarchive', 'pocof2proarchive',
            'pocof4gtarchive', 'xiaomimi10tproarchive', 'xiaomi11tproarchive',
            'xiaomi12proarchive', 'galaxys10plusarchive', 'galaxys20ultraarchive',
            'galaxynote10plusarchive', 'galaxynote20ultraarchive', 'huaweip30proarchive',
            'huaweimate40proarchive', 'honor20proarchive', 'honor30proarchive',
            'honormagic4proarchive', 'nokia9pureviewarchive', 'motorolaedge30fusionarchive',
            'motorolarazr5garchive', 'sonyxperia5iiarchive', 'sonyxperia1iiiarchive',
            'lgv50archive', 'nokia8siroccoarchive'
        ]) then
            raise exception 'Эти редкие телефоны нельзя передавать через обмен.';
        end if;
    end loop;
end;
$$;

create or replace function public.assert_has_phones(p_inventory jsonb, p_counts jsonb)
returns void
language plpgsql
immutable
set search_path = public, pg_temp
as $$
declare
    v_item record;
begin
    for v_item in select key, value from jsonb_each(p_counts) loop
        if coalesce((p_inventory ->> v_item.key)::integer, 0) < (v_item.value #>> '{}')::integer then
            raise exception 'В коллекции больше нет выбранного телефона.';
        end if;
    end loop;
end;
$$;

create or replace function public.transfer_phones(
    p_inventory jsonb,
    p_removed jsonb,
    p_added jsonb
)
returns jsonb
language plpgsql
immutable
set search_path = public, pg_temp
as $$
declare
    v_result jsonb := coalesce(p_inventory, '{}'::jsonb);
    v_item record;
    v_remaining integer;
begin
    for v_item in select key, value from jsonb_each(p_removed) loop
        v_remaining := coalesce((v_result ->> v_item.key)::integer, 0)
            - (v_item.value #>> '{}')::integer;
        if v_remaining > 0 then
            v_result := jsonb_set(v_result, array[v_item.key], to_jsonb(v_remaining), true);
        else
            v_result := v_result - v_item.key;
        end if;
    end loop;
    for v_item in select key, value from jsonb_each(p_added) loop
        v_remaining := coalesce((v_result ->> v_item.key)::integer, 0)
            + (v_item.value #>> '{}')::integer;
        v_result := jsonb_set(v_result, array[v_item.key], to_jsonb(v_remaining), true);
    end loop;
    return v_result;
end;
$$;

create or replace function public.merge_discoveries(p_game jsonb, p_counts jsonb)
returns jsonb
language sql
immutable
set search_path = public, pg_temp
as $$
    select coalesce(jsonb_agg(to_jsonb(phone_id)), '[]'::jsonb)
    from (
        select distinct discovered.value as phone_id
        from jsonb_array_elements_text(
            (case
                when jsonb_typeof(p_game -> 'discoveredPhones') = 'array'
                    then p_game -> 'discoveredPhones'
                else '[]'::jsonb
            end)
            || to_jsonb(array(select jsonb_object_keys(p_counts)))
        ) as discovered(value)
    ) as unique_phones;
$$;

create or replace function public.update_public_profile(
    p_display_name text,
    p_avatar_phone_id text
)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        raise exception 'Войди в аккаунт.' using errcode = '28000';
    end if;
    if char_length(btrim(p_display_name)) not between 2 and 24 then
        raise exception 'Имя должно содержать от 2 до 24 символов.';
    end if;
    if p_avatar_phone_id is null
        or (p_avatar_phone_id <> '' and p_avatar_phone_id !~ '^[A-Za-z0-9]+$') then
        raise exception 'Некорректный аватар.';
    end if;
    update public.profiles
    set display_name = btrim(p_display_name), avatar_phone_id = p_avatar_phone_id
    where id = v_uid;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.send_friend_request(p_email text)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_target_uid uuid;
    v_sender_name text;
begin
    if v_uid is null then
        raise exception 'Войди в аккаунт.' using errcode = '28000';
    end if;
    if p_email is null or btrim(p_email) !~ '^[^[:space:]@]+@[^[:space:]@]+\.[^[:space:]@]+$' then
        raise exception 'Укажи корректный email.';
    end if;
    select user_id into v_target_uid
    from public.private_emails
    where email_lower = lower(btrim(p_email));
    if v_target_uid is null then
        raise exception 'Аккаунт с таким email не найден.';
    end if;
    if v_target_uid = v_uid then
        raise exception 'Нельзя добавить самого себя.';
    end if;
    if exists (
        select 1 from public.friendships
        where user_id = v_uid and friend_id = v_target_uid
    ) then
        raise exception 'Вы уже друзья.';
    end if;
    if exists (
        select 1 from public.friend_requests
        where from_uid = v_uid and to_uid = v_target_uid
    ) then
        raise exception 'Запрос уже отправлен.';
    end if;
    select display_name into v_sender_name from public.profiles where id = v_uid;
    insert into public.friend_requests (from_uid, to_uid, display_name)
    values (v_uid, v_target_uid, coalesce(v_sender_name, 'Игрок'));
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.respond_to_friend_request(
    p_from_uid uuid,
    p_accept boolean
)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        raise exception 'Войди в аккаунт.' using errcode = '28000';
    end if;
    if p_from_uid = v_uid then
        raise exception 'Некорректный запрос.';
    end if;
    perform 1 from public.friend_requests
    where from_uid = p_from_uid and to_uid = v_uid
    for update;
    if not found then
        raise exception 'Запрос или профиль уже недоступен.';
    end if;
    if p_accept then
        insert into public.friendships (user_id, friend_id)
        values (v_uid, p_from_uid), (p_from_uid, v_uid)
        on conflict do nothing;
    end if;
    delete from public.friend_requests
    where from_uid = p_from_uid and to_uid = v_uid;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.list_friends()
returns table (uid uuid, display_name text, avatar_phone_id text)
language sql
security definer
set search_path = public, auth, pg_temp
as $$
    select p.id, p.display_name, p.avatar_phone_id
    from public.friendships f
    join public.profiles p on p.id = f.friend_id
    where f.user_id = auth.uid()
    order by p.display_name;
$$;

create or replace function public.list_friend_requests()
returns table (uid uuid, display_name text)
language sql
security definer
set search_path = public, auth, pg_temp
as $$
    select r.from_uid, r.display_name
    from public.friend_requests r
    where r.to_uid = auth.uid()
    order by r.created_at;
$$;

create or replace function public.list_incoming_trades()
returns table (
    id uuid,
    from_uid uuid,
    from_name text,
    offered_phones jsonb,
    requested_phones jsonb,
    requested_coins integer
)
language sql
security definer
set search_path = public, auth, pg_temp
as $$
    select t.id, t.from_uid, t.from_name, t.offered_phones,
        t.requested_phones, t.requested_coins
    from public.trades t
    where t.to_uid = auth.uid() and t.status = 'open'
    order by t.created_at desc;
$$;

create or replace function public.get_friend_game(p_friend_uid uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_game jsonb;
begin
    if v_uid is null then
        raise exception 'Войди в аккаунт.' using errcode = '28000';
    end if;
    if not exists (
        select 1 from public.friendships
        where user_id = v_uid and friend_id = p_friend_uid
    ) then
        raise exception 'Этого игрока нет в списке друзей.';
    end if;
    select game into v_game from public.profiles where id = p_friend_uid;
    if not found then
        raise exception 'Профиль друга не найден.';
    end if;
    return v_game;
end;
$$;

create or replace function public.create_trade_offer(
    p_friend_uid uuid,
    p_offered_phones jsonb,
    p_requested_phones jsonb,
    p_requested_coins integer
)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_game jsonb;
    v_inventory jsonb;
    v_sender_name text;
begin
    if v_uid is null then
        raise exception 'Войди в аккаунт.' using errcode = '28000';
    end if;
    if p_friend_uid = v_uid then
        raise exception 'Нельзя обмениваться с самим собой.';
    end if;
    if p_requested_coins is null or p_requested_coins < 0 or p_requested_coins > 1000000 then
        raise exception 'Некорректная цена в монетах.';
    end if;
    perform public.validate_phone_counts(p_offered_phones);
    perform public.validate_phone_counts(p_requested_phones);
    if p_offered_phones = '{}'::jsonb then
        raise exception 'В предложении должен быть телефон.';
    end if;
    if not exists (
        select 1 from public.friendships
        where user_id = v_uid and friend_id = p_friend_uid
    ) then
        raise exception 'Обмен доступен только между друзьями.';
    end if;
    select game into v_game from public.profiles where id = v_uid;
    if not found then
        raise exception 'Профиль отправителя не найден.';
    end if;
    v_inventory := case
        when jsonb_typeof(v_game -> 'inventory') = 'object' then v_game -> 'inventory'
        else '{}'::jsonb
    end;
    perform public.assert_has_phones(v_inventory, p_offered_phones);
    select display_name into v_sender_name from public.profiles where id = v_uid;
    insert into public.trades (
        from_uid, to_uid, from_name, offered_phones, requested_phones, requested_coins
    ) values (
        v_uid, p_friend_uid, coalesce(v_sender_name, 'Игрок'),
        p_offered_phones, p_requested_phones, p_requested_coins
    );
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.accept_trade(p_trade_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_trade public.trades%rowtype;
    v_from_game jsonb;
    v_to_game jsonb;
    v_from_inventory jsonb;
    v_to_inventory jsonb;
    v_from_balance numeric;
    v_to_balance numeric;
    v_next_from_inventory jsonb;
    v_next_to_inventory jsonb;
begin
    if v_uid is null then
        raise exception 'Войди в аккаунт.' using errcode = '28000';
    end if;
    select * into v_trade from public.trades where id = p_trade_id for update;
    if not found or v_trade.status <> 'open' then
        raise exception 'Предложение уже закрыто.';
    end if;
    if v_trade.to_uid <> v_uid then
        raise exception 'Это предложение адресовано другому игроку.';
    end if;
    if not exists (
        select 1 from public.friendships
        where user_id = v_trade.from_uid and friend_id = v_trade.to_uid
    ) then
        raise exception 'Обмен доступен только между друзьями.';
    end if;
    perform public.validate_phone_counts(v_trade.offered_phones);
    perform public.validate_phone_counts(v_trade.requested_phones);

    select game into v_from_game from public.profiles where id = v_trade.from_uid for update;
    if not found then
        raise exception 'Профиль отправителя не найден.';
    end if;
    select game into v_to_game from public.profiles where id = v_trade.to_uid for update;
    if not found then
        raise exception 'Профиль получателя не найден.';
    end if;
    v_from_game := case when jsonb_typeof(v_from_game) = 'object' then v_from_game else '{}'::jsonb end;
    v_to_game := case when jsonb_typeof(v_to_game) = 'object' then v_to_game else '{}'::jsonb end;
    v_from_inventory := case
        when jsonb_typeof(v_from_game -> 'inventory') = 'object' then v_from_game -> 'inventory'
        else '{}'::jsonb
    end;
    v_to_inventory := case
        when jsonb_typeof(v_to_game -> 'inventory') = 'object' then v_to_game -> 'inventory'
        else '{}'::jsonb
    end;
    perform public.assert_has_phones(v_from_inventory, v_trade.offered_phones);
    perform public.assert_has_phones(v_to_inventory, v_trade.requested_phones);

    v_from_balance := case
        when jsonb_typeof(v_from_game -> 'balance') = 'number'
            then (v_from_game ->> 'balance')::numeric
        else 0
    end;
    v_to_balance := case
        when jsonb_typeof(v_to_game -> 'balance') = 'number'
            then (v_to_game ->> 'balance')::numeric
        else 0
    end;
    if v_from_balance <> trunc(v_from_balance) or v_to_balance <> trunc(v_to_balance)
        or v_from_balance < 0 or v_to_balance < 0
        or v_from_balance > 2147483647 or v_to_balance > 2147483647 then
        raise exception 'В игровом балансе обнаружены некорректные данные.';
    end if;
    if v_to_balance < v_trade.requested_coins then
        raise exception 'У друга не хватает монет.';
    end if;
    if v_from_balance + v_trade.requested_coins > 2147483647 then
        raise exception 'Баланс отправителя превышает допустимый предел.';
    end if;

    v_next_from_inventory := public.transfer_phones(
        v_from_inventory, v_trade.offered_phones, v_trade.requested_phones
    );
    v_next_to_inventory := public.transfer_phones(
        v_to_inventory, v_trade.requested_phones, v_trade.offered_phones
    );
    update public.profiles
    set game = jsonb_set(
        jsonb_set(
            jsonb_set(v_from_game, '{inventory}', v_next_from_inventory, true),
            '{balance}', to_jsonb(v_from_balance + v_trade.requested_coins), true
        ),
        '{discoveredPhones}',
        public.merge_discoveries(v_from_game, v_trade.requested_phones),
        true
    )
    where id = v_trade.from_uid;
    update public.profiles
    set game = jsonb_set(
        jsonb_set(
            jsonb_set(v_to_game, '{inventory}', v_next_to_inventory, true),
            '{balance}', to_jsonb(v_to_balance - v_trade.requested_coins), true
        ),
        '{discoveredPhones}',
        public.merge_discoveries(v_to_game, v_trade.offered_phones),
        true
    )
    where id = v_trade.to_uid;
    update public.trades
    set status = 'accepted'
    where id = v_trade.id;
    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.close_trade(p_trade_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_trade public.trades%rowtype;
begin
    if v_uid is null then
        raise exception 'Войди в аккаунт.' using errcode = '28000';
    end if;
    select * into v_trade from public.trades where id = p_trade_id for update;
    if not found or v_trade.status <> 'open' then
        raise exception 'Предложение уже закрыто.';
    end if;
    if v_trade.from_uid <> v_uid and v_trade.to_uid <> v_uid then
        raise exception 'Нельзя закрыть чужое предложение.';
    end if;
    update public.trades set status = 'closed' where id = v_trade.id;
    return jsonb_build_object('ok', true);
end;
$$;

revoke execute on function public.handle_new_auth_user() from public, anon, authenticated;
revoke execute on function public.handle_auth_email_update() from public, anon, authenticated;
revoke execute on function public.validate_phone_counts(jsonb) from public, anon, authenticated;
revoke execute on function public.assert_has_phones(jsonb, jsonb) from public, anon, authenticated;
revoke execute on function public.transfer_phones(jsonb, jsonb, jsonb) from public, anon, authenticated;
revoke execute on function public.merge_discoveries(jsonb, jsonb) from public, anon, authenticated;

revoke execute on function public.ensure_profile() from public, anon;
revoke execute on function public.update_public_profile(text, text) from public, anon;
revoke execute on function public.send_friend_request(text) from public, anon;
revoke execute on function public.respond_to_friend_request(uuid, boolean) from public, anon;
revoke execute on function public.list_friends() from public, anon;
revoke execute on function public.list_friend_requests() from public, anon;
revoke execute on function public.list_incoming_trades() from public, anon;
revoke execute on function public.get_friend_game(uuid) from public, anon;
revoke execute on function public.create_trade_offer(uuid, jsonb, jsonb, integer) from public, anon;
revoke execute on function public.accept_trade(uuid) from public, anon;
revoke execute on function public.close_trade(uuid) from public, anon;

grant execute on function public.ensure_profile() to authenticated;
grant execute on function public.update_public_profile(text, text) to authenticated;
grant execute on function public.send_friend_request(text) to authenticated;
grant execute on function public.respond_to_friend_request(uuid, boolean) to authenticated;
grant execute on function public.list_friends() to authenticated;
grant execute on function public.list_friend_requests() to authenticated;
grant execute on function public.list_incoming_trades() to authenticated;
grant execute on function public.get_friend_game(uuid) to authenticated;
grant execute on function public.create_trade_offer(uuid, jsonb, jsonb, integer) to authenticated;
grant execute on function public.accept_trade(uuid) to authenticated;
grant execute on function public.close_trade(uuid) to authenticated;
