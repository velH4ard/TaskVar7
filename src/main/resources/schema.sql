create table if not exists disk_types (
    id integer generated always as identity primary key,
    name text not null,
    name_key text not null unique
);

create table if not exists categories (
    id integer generated always as identity primary key,
    name text not null,
    name_key text not null unique
);

create table if not exists disks (
    id integer generated always as identity primary key,
    name text not null,
    description text not null,
    type_id integer not null references disk_types(id)
);

create table if not exists disk_categories (
    disk_id integer not null references disks(id) on delete cascade,
    category_id integer not null references categories(id),
    position integer not null,
    primary key (disk_id, category_id),
    unique (disk_id, position)
);

create table if not exists task7_setup (version integer primary key);

with first_run as (
    insert into task7_setup values (1) on conflict do nothing returning version
), seed_types as (
    insert into disk_types (name, name_key)
    select name, name_key from (values (1, 'DVD', 'dvd'), (2, 'CD-R', 'cd-r'), (3, 'mini-disc', 'mini-disc')) as names(n, name, name_key)
    where exists (select 1 from first_run)
    order by n
)
insert into categories (name, name_key)
select name, name_key from (values (1, 'фильмы', 'фильмы'), (2, 'музыка', 'музыка'), (3, 'ПО', 'по')) as names(n, name, name_key)
where exists (select 1 from first_run)
order by n;
