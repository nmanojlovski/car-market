-- Reports: a user tells the admins that another user, or one of their listings, is a problem (see the README's
-- "Reports" section). Admins see who reported whom, and mark each report resolved or dismissed.
CREATE TABLE report (
    id                  varchar(36)   PRIMARY KEY,
    -- Empty once the reporter deletes their account; the report itself stays for the admins
    reporter_id         varchar(36)   REFERENCES account (id) ON DELETE SET NULL,
    -- The account being reported. A report about a deleted account has nothing left to act on, so it goes too.
    reported_account_id varchar(36)   NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    -- The listing, when the report is about one. Empty for a report about the seller, or once the car is deleted;
    -- car_title keeps what it was, so the admins still know.
    car_id              varchar(36)   REFERENCES car (id) ON DELETE SET NULL,
    car_title           varchar(80),
    reason              varchar(20)   NOT NULL,
    description         varchar(1000),
    status              varchar(10)   NOT NULL DEFAULT 'OPEN',
    handled_by_id       varchar(36)   REFERENCES account (id) ON DELETE SET NULL,
    handled_at          timestamp,
    created_at          timestamp     NOT NULL,
    updated_at          timestamp     NOT NULL,
    CONSTRAINT report_reason_check CHECK (reason IN ('ABUSE', 'WRONG_INFO', 'WRONG_PHOTOS', 'FRAUD', 'SPAM', 'SOLD', 'OTHER')),
    CONSTRAINT report_status_check CHECK (status IN ('OPEN', 'RESOLVED', 'DISMISSED'))
);

CREATE INDEX idx_report_status ON report (status, created_at);
CREATE INDEX idx_report_reported ON report (reported_account_id);
