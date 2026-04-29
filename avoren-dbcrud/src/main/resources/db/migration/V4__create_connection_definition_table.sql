create table if not exists connection_definitions (
    id varchar(255) primary key,
    definition_json clob not null
);
