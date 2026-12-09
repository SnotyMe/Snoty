ALTER TABLE localauth_account ALTER COLUMN roles DROP DEFAULT;

ALTER TABLE localauth_account
  ALTER COLUMN roles TYPE JSONB USING to_jsonb(roles);

ALTER TABLE localauth_account ALTER COLUMN roles SET DEFAULT '[]'::jsonb;
