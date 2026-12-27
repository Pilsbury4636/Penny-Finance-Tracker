-- Finds one account's transactions, latest first, without reading everyone else's.
create index ix_transactions_account_date on transactions (account_id, transaction_date, id);
