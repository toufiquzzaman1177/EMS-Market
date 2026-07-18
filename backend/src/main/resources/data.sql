-- This file auto-runs on startup if spring.sql.init.mode=always is set (optional)
-- With ddl-auto=update, you can insert this manually via psql after first run.

INSERT INTO categories (category_name) VALUES ('Electronics'), ('Fashion'), ('Home & Kitchen'), ('Books'), ('Beauty')
ON CONFLICT DO NOTHING;
