-- activities must not prevent an account from being deleted
ALTER TABLE activity DROP CONSTRAINT activity_actor_id_fkey;
ALTER TABLE activity ADD CONSTRAINT activity_actor_id_fkey FOREIGN KEY (actor_id) REFERENCES account (id) ON DELETE CASCADE;

ALTER TABLE activity_subscriber DROP CONSTRAINT activity_subscriber_activity_id_fkey;
ALTER TABLE activity_subscriber ADD CONSTRAINT activity_subscriber_activity_id_fkey FOREIGN KEY (activity_id) REFERENCES activity (id) ON DELETE CASCADE;

ALTER TABLE activity_subscriber DROP CONSTRAINT activity_subscriber_account_id_fkey;
ALTER TABLE activity_subscriber ADD CONSTRAINT activity_subscriber_account_id_fkey FOREIGN KEY (account_id) REFERENCES account (id) ON DELETE CASCADE;
