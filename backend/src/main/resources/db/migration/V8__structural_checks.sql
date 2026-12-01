ALTER TABLE users ADD CONSTRAINT nonblank_password_hash CHECK(length(btrim(password_hash))>0);
ALTER TABLE notifications ADD CONSTRAINT nonblank_notice_content CHECK(length(btrim(title))>0 AND length(btrim(message))>0);
