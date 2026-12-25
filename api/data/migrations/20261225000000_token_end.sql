-- When a token ends. The login of a browser does, one of a device (NULL) does not.
ALTER TABLE api_token
    ADD COLUMN expires_at timestamptz;
