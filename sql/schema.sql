create database if not exists journal_app;
use journal_app;

create table if not exists customers (
    id bigint primary key auto_increment,
    email varchar(255) not null unique,
    full_name varchar(120) not null,
    password_hash varchar(255) not null,
    created_at timestamp not null default current_timestamp
);

create table if not exists journal_entries (
    id bigint primary key auto_increment,
    customer_id bigint not null,
    title varchar(120) not null,
    content text not null,
    created_at timestamp not null default current_timestamp,
    updated_at timestamp not null default current_timestamp on update current_timestamp,
    constraint fk_journal_entries_customer
        foreign key (customer_id) references customers (id)
        on delete cascade
);
