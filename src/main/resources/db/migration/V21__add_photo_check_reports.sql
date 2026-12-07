-- Reports made by the photo check (see the README's "Photo check"), which have no reporter
ALTER TABLE report DROP CONSTRAINT report_reason_check;
ALTER TABLE report ADD CONSTRAINT report_reason_check
    CHECK (reason IN ('ABUSE', 'WRONG_INFO', 'WRONG_PHOTOS', 'FRAUD', 'SPAM', 'SOLD', 'OTHER', 'PHOTO_CHECK'));
