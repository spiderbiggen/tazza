-- Until the end of the transaction, for the trigger stamp_edit.
SELECT SET_CONFIG('tazza.edited_at', ($1::timestamptz)::text, TRUE)
