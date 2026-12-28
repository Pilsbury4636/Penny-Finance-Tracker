-- Demo users are made by the "Try the demo" button and deleted once their login has ended.
alter table users add column demo boolean not null default false;
