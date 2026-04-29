create table if not exists editor_definitions (
    id varchar(255) primary key,
    definition_json clob not null
);

create table if not exists profile_definitions (
    id varchar(255) primary key,
    definition_json clob not null
);

create table if not exists generator_definitions (
    id varchar(255) primary key,
    definition_json clob not null
);
