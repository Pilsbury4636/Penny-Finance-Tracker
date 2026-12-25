-- One row per active login. Deleting a row cancels that login's token.
create table login_sessions (
    id         uuid   primary key,
    user_id    bigint not null,
    expires_at timestamp(6) with time zone not null,
    constraint fk_login_sessions_user foreign key (user_id) references users (id) on delete cascade
);

create index ix_login_sessions_user on login_sessions (user_id);
create index ix_login_sessions_expires on login_sessions (expires_at);
