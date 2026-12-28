-- A transfer is one row: the money leaves account_id and arrives in to_account_id.
alter table transactions
    add column to_account_id bigint,
    add constraint fk_transactions_to_account foreign key (to_account_id) references accounts (id),
    drop constraint ck_transactions_type,
    add constraint ck_transactions_type check (transaction_type in ('INCOME', 'EXPENSE', 'TRANSFER')),
    add constraint ck_transactions_transfer check ((transaction_type = 'TRANSFER') = (to_account_id is not null)),
    add constraint ck_transactions_two_accounts check (to_account_id <> account_id);

create index ix_transactions_to_account on transactions (to_account_id);

-- Checking whether a category is still in use would otherwise read every transaction.
create index ix_transactions_category on transactions (category_id);
