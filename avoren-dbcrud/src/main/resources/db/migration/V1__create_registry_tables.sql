create table if not exists editor_registry_entries (
    id varchar(255) primary key,
    editor_key varchar(255) not null unique,
    title varchar(255) not null,
    system_id varchar(255),
    schema_id varchar(255),
    object_name varchar(255),
    purpose varchar(255),
    owner varchar(255),
    status varchar(255),
    tags varchar(2000),
    description varchar(2000)
);

create table if not exists profile_registry_entries (
    id varchar(255) primary key,
    profile_key varchar(255) not null unique,
    editor_id varchar(255) not null,
    profile_name varchar(255) not null,
    title varchar(255) not null,
    owner varchar(255),
    status varchar(255),
    tags varchar(2000),
    description varchar(2000)
);

create table if not exists generator_registry_entries (
    id varchar(255) primary key,
    generator_key varchar(255) not null unique,
    title varchar(255) not null,
    system_id varchar(255),
    object_name varchar(255),
    owner varchar(255),
    status varchar(255),
    tags varchar(2000),
    description varchar(2000)
);
