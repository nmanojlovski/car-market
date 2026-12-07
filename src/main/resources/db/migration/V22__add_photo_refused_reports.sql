-- Reports about photos the photo check turned away (see the README's "Photo check")
ALTER TABLE report DROP CONSTRAINT report_reason_check;
ALTER TABLE report ADD CONSTRAINT report_reason_check
    CHECK (reason IN ('ABUSE', 'WRONG_INFO', 'WRONG_PHOTOS', 'FRAUD', 'SPAM', 'SOLD', 'OTHER', 'PHOTO_CHECK',
                      'PHOTO_REFUSED'));
