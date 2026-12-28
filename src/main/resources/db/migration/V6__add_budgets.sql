-- What the user wants to spend on a category each month. Null means no budget.
alter table categories
    add column monthly_budget numeric(19, 4),
    add constraint ck_categories_budget check (monthly_budget > 0);
