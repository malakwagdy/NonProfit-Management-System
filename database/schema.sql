-- User Management

CREATE TABLE IF NOT EXISTS Users (
    user_id           SERIAL       PRIMARY KEY,
    user_type         VARCHAR(20)  NOT NULL
                      CHECK (user_type IN ('ADMIN', 'DONOR', 'VOLUNTEER', 'BENEFICIARY')),
    first_name        VARCHAR(100) NOT NULL,
    last_name         VARCHAR(100) NOT NULL,
    email             VARCHAR(255) NOT NULL,
    phone_number      VARCHAR(30),
    password_hash     VARCHAR(255) NOT NULL,
    address           VARCHAR(255),
    registration_date TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    preferred_channel VARCHAR(20)  NOT NULL DEFAULT 'EMAIL'
                      CHECK (preferred_channel IN ('EMAIL', 'SMS', 'SOCIAL_MEDIA'))
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email_lower ON Users (LOWER(email));
CREATE INDEX IF NOT EXISTS ix_users_user_type ON Users (user_type);

CREATE TABLE IF NOT EXISTS AdministratorDetails (
    user_id      INT          PRIMARY KEY REFERENCES Users (user_id) ON DELETE CASCADE,
    department   VARCHAR(100),
    access_level INT          NOT NULL DEFAULT 0 CHECK (access_level IN (0, 1))
);

CREATE TABLE IF NOT EXISTS DonorDetails (
    user_id             INT           PRIMARY KEY REFERENCES Users (user_id) ON DELETE CASCADE,
    donation_preference VARCHAR(255),
    total_donated       NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (total_donated >= 0)
);

CREATE TABLE IF NOT EXISTS VolunteerDetails (
    user_id               INT           PRIMARY KEY REFERENCES Users (user_id) ON DELETE CASCADE,
    availability          VARCHAR(255),
    total_volunteer_hours NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (total_volunteer_hours >= 0)
);

CREATE TABLE IF NOT EXISTS VolunteerSkills (
    user_id INT          NOT NULL REFERENCES Users (user_id) ON DELETE CASCADE,
    skill   VARCHAR(100) NOT NULL,
    PRIMARY KEY (user_id, skill)
);

CREATE TABLE IF NOT EXISTS VolunteerActivities (
    user_id  INT          NOT NULL REFERENCES Users (user_id) ON DELETE CASCADE,
    activity VARCHAR(100) NOT NULL,
    PRIMARY KEY (user_id, activity)
);

CREATE TABLE IF NOT EXISTS BeneficiaryDetails (
    user_id            INT         PRIMARY KEY REFERENCES Users (user_id) ON DELETE CASCADE,
    family_size        INT         NOT NULL DEFAULT 1 CHECK (family_size >= 1),
    eligibility_status VARCHAR(20) NOT NULL DEFAULT 'PENDING_REVIEW'
                       CHECK (eligibility_status IN ('PENDING_REVIEW', 'ELIGIBLE', 'INELIGIBLE'))
);


-- Lookup Tables


CREATE TABLE IF NOT EXISTS NeedCategories (
    need_category_id INT          PRIMARY KEY,
    name             VARCHAR(100) NOT NULL UNIQUE CHECK (btrim(name) <> ''),
    description      TEXT         NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS BeneficiaryNeeds (
    need_id  SERIAL       PRIMARY KEY,
    user_id  INT          NOT NULL REFERENCES Users (user_id) ON DELETE CASCADE,
    category VARCHAR(100) NOT NULL,
    UNIQUE (user_id, category)
);

CREATE TABLE IF NOT EXISTS ResourceCategories (
    resource_category_id INT          PRIMARY KEY,
    name                 VARCHAR(100) NOT NULL UNIQUE CHECK (btrim(name) <> ''),
    description          TEXT         NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS ImpactIndicators (
    indicator_id     INT          PRIMARY KEY,
    name             VARCHAR(100) NOT NULL UNIQUE CHECK (btrim(name) <> ''),
    unit             VARCHAR(50)  NOT NULL CHECK (btrim(unit) <> ''),
    higher_is_better BOOLEAN      NOT NULL DEFAULT TRUE
);


-- Event Management

CREATE TABLE IF NOT EXISTS Events (
    event_id    INT          PRIMARY KEY,
    event_name  VARCHAR(150) NOT NULL,
    description TEXT,
    event_type  VARCHAR(30)  NOT NULL
                CHECK (event_type IN ('FUNDRAISER', 'WORKSHOP', 'OUTREACH_PROGRAM', 'OTHER')),
    event_date  TIMESTAMP    NOT NULL,
    location    VARCHAR(255),
    capacity    INT          NOT NULL CHECK (capacity > 0),
    status      VARCHAR(20)  NOT NULL DEFAULT 'SCHEDULED'
                CHECK (status IN ('SCHEDULED', 'FULL', 'COMPLETED', 'CANCELLED')),
    created_by  INT          REFERENCES Users (user_id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS ix_events_date   ON Events (event_date);
CREATE INDEX IF NOT EXISTS ix_events_status ON Events (status);

CREATE TABLE IF NOT EXISTS EventRequiredSkills (
    event_id INT          NOT NULL REFERENCES Events (event_id) ON DELETE CASCADE,
    skill    VARCHAR(100) NOT NULL,
    PRIMARY KEY (event_id, skill)
);

CREATE TABLE IF NOT EXISTS EventRegistrations (
    registration_id   INT         PRIMARY KEY,
    event_id          INT         NOT NULL REFERENCES Events (event_id) ON DELETE CASCADE,
    participant_id    INT         NOT NULL REFERENCES Users (user_id)   ON DELETE CASCADE,
    registration_date TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ticket_number     VARCHAR(50) NOT NULL UNIQUE,
    attendance_status VARCHAR(20) NOT NULL DEFAULT 'REGISTERED'
                      CHECK (attendance_status IN ('REGISTERED', 'ATTENDED', 'ABSENT', 'CANCELLED'))
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_event_registrations_active
    ON EventRegistrations (event_id, participant_id)
    WHERE attendance_status <> 'CANCELLED';

CREATE TABLE IF NOT EXISTS EventDonorSubscriptions (
    event_id      INT       NOT NULL REFERENCES Events (event_id) ON DELETE CASCADE,
    donor_id      INT       NOT NULL REFERENCES Users (user_id)   ON DELETE CASCADE,
    subscribed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (event_id, donor_id)
);

CREATE TABLE IF NOT EXISTS EventReminders (
    event_id INT       PRIMARY KEY REFERENCES Events (event_id) ON DELETE CASCADE,
    sent_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);


-- Donation Management

CREATE TABLE IF NOT EXISTS Donations (
    donation_id   INT           PRIMARY KEY,
    donor_id      INT           NOT NULL REFERENCES Users (user_id) ON DELETE RESTRICT,
    donation_type VARCHAR(20)   NOT NULL
                  CHECK (donation_type IN ('ONLINE', 'CHECK', 'IN_KIND')),
    amount        NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (amount >= 0),
    donation_date TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status        VARCHAR(20)   NOT NULL DEFAULT 'PENDING'
                  CHECK (status IN ('PENDING', 'VALIDATED', 'PROCESSED', 'REJECTED', 'REFUNDED')),
    description   TEXT
);

CREATE INDEX IF NOT EXISTS ix_donations_donor ON Donations (donor_id);
CREATE INDEX IF NOT EXISTS ix_donations_date  ON Donations (donation_date);

CREATE TABLE IF NOT EXISTS OnlineDonationDetails (
    donation_id       INT          PRIMARY KEY REFERENCES Donations (donation_id) ON DELETE CASCADE,
    payment_platform  VARCHAR(50)  NOT NULL CHECK (payment_platform IN ('Stripe', 'PayPal')),
    transaction_id    VARCHAR(100) NOT NULL CHECK (btrim(transaction_id) <> ''),
    payment_reference VARCHAR(100),
    UNIQUE (payment_platform, transaction_id)
);

CREATE TABLE IF NOT EXISTS CheckDonationDetails (
    donation_id    INT          PRIMARY KEY REFERENCES Donations (donation_id) ON DELETE CASCADE,
    check_number   VARCHAR(50)  NOT NULL,
    bank_name      VARCHAR(100) NOT NULL,
    clearance_date DATE,
    cleared        BOOLEAN      NOT NULL DEFAULT FALSE,
    UNIQUE (bank_name, check_number)
);

CREATE TABLE IF NOT EXISTS InKindDonationDetails (
    donation_id     INT           PRIMARY KEY REFERENCES Donations (donation_id) ON DELETE CASCADE,
    estimated_value NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (estimated_value >= 0)
);

CREATE TABLE IF NOT EXISTS DonatedItems (
    item_id         SERIAL        PRIMARY KEY,
    donation_id     INT           NOT NULL REFERENCES InKindDonationDetails (donation_id) ON DELETE CASCADE,
    item_name       VARCHAR(150)  NOT NULL,
    category        VARCHAR(30)   NOT NULL
                    CHECK (category IN ('CLOTHING', 'ELECTRONICS', 'FURNITURE', 'TOYS', 'BOOKS',
                                        'SPORTS_EQUIPMENT', 'MEDICAL_SUPPLIES', 'OTHER')),
    item_condition  VARCHAR(10)   NOT NULL
                    CHECK (item_condition IN ('NEW', 'GOOD', 'FAIR', 'POOR')),
    quantity        INT           NOT NULL CHECK (quantity > 0),
    estimated_value NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (estimated_value >= 0)
);


-- Volunteer Management

CREATE TABLE IF NOT EXISTS VolunteerAssignments (
    assignment_id    INT           PRIMARY KEY,
    volunteer_id     INT           NOT NULL REFERENCES Users (user_id)   ON DELETE CASCADE,
    event_id         INT           NOT NULL REFERENCES Events (event_id) ON DELETE CASCADE,
    task_description TEXT          NOT NULL,
    assignment_date  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    hours_completed  NUMERIC(8,2)  NOT NULL DEFAULT 0 CHECK (hours_completed >= 0),
    status           VARCHAR(20)   NOT NULL DEFAULT 'ASSIGNED'
                     CHECK (status IN ('ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    assigned_by      INT           REFERENCES Users (user_id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS ix_assignments_volunteer ON VolunteerAssignments (volunteer_id);
CREATE INDEX IF NOT EXISTS ix_assignments_event     ON VolunteerAssignments (event_id);

CREATE TABLE IF NOT EXISTS VolunteerAuditLog (
    audit_id         SERIAL      PRIMARY KEY,
    entry_time       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    administrator_id INT         NOT NULL REFERENCES Users (user_id) ON DELETE RESTRICT,
    action           VARCHAR(20) NOT NULL CHECK (action IN ('EXECUTED', 'UNDONE')),
    description      TEXT        NOT NULL
);


-- Beneficiary Management

CREATE TABLE IF NOT EXISTS Resources (
    resource_id          INT          PRIMARY KEY,
    resource_name        VARCHAR(150) NOT NULL CHECK (btrim(resource_name) <> ''),
    resource_category_id INT          NOT NULL REFERENCES ResourceCategories (resource_category_id),
    assistance_type      VARCHAR(20)  NOT NULL CHECK (assistance_type IN ('GOODS', 'SERVICE')),
    available_quantity   INT          NOT NULL DEFAULT 0 CHECK (available_quantity >= 0),
    unit                 VARCHAR(50)  NOT NULL CHECK (btrim(unit) <> ''),
    description          TEXT         NOT NULL DEFAULT '',
    active               BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS ResourceDistributions (
    distribution_id   INT         PRIMARY KEY,
    beneficiary_id    INT         NOT NULL REFERENCES Users (user_id)         ON DELETE CASCADE,
    resource_id       INT         NOT NULL REFERENCES Resources (resource_id) ON DELETE RESTRICT,
    quantity          INT         NOT NULL CHECK (quantity > 0),
    request_date      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at       TIMESTAMP,
    reviewed_by       INT         REFERENCES Users (user_id) ON DELETE SET NULL,
    decision_reason   TEXT,
    distribution_date TIMESTAMP,
    distributed_by    INT         REFERENCES Users (user_id) ON DELETE SET NULL,
    notes             TEXT        NOT NULL DEFAULT '',
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                      CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'DISTRIBUTED')),
    CONSTRAINT ck_distribution_review CHECK (
        (status = 'PENDING' AND reviewed_at IS NULL AND decision_reason IS NULL)
        OR (status <> 'PENDING' AND reviewed_at IS NOT NULL
            AND decision_reason IS NOT NULL AND btrim(decision_reason) <> '')
    ),
    CONSTRAINT ck_distribution_delivery CHECK (
        (status = 'DISTRIBUTED') = (distribution_date IS NOT NULL)
    )
);

CREATE INDEX IF NOT EXISTS ix_distributions_beneficiary ON ResourceDistributions (beneficiary_id);
CREATE INDEX IF NOT EXISTS ix_distributions_resource    ON ResourceDistributions (resource_id);

CREATE TABLE IF NOT EXISTS ImpactAssessments (
    assessment_id   INT            PRIMARY KEY,
    beneficiary_id  INT            NOT NULL REFERENCES Users (user_id)   ON DELETE CASCADE,
    program_id      INT            NOT NULL REFERENCES Events (event_id) ON DELETE CASCADE,
    indicator_id    INT            NOT NULL REFERENCES ImpactIndicators (indicator_id),
    assessment_date DATE           NOT NULL DEFAULT CURRENT_DATE,
    baseline_value  NUMERIC(14,4)  NOT NULL,
    current_value   NUMERIC(14,4)  NOT NULL,
    notes           TEXT           NOT NULL DEFAULT ''
);

CREATE INDEX IF NOT EXISTS ix_assessments_beneficiary ON ImpactAssessments (beneficiary_id);
CREATE INDEX IF NOT EXISTS ix_assessments_program     ON ImpactAssessments (program_id);

CREATE TABLE IF NOT EXISTS BeneficiaryAccessLog (
    log_id     SERIAL       PRIMARY KEY,
    logged_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_id    INT          REFERENCES Users (user_id) ON DELETE SET NULL,
    action     VARCHAR(100) NOT NULL,
    allowed    BOOLEAN      NOT NULL
);


-- Document Generation

CREATE TABLE IF NOT EXISTS Documents (
    document_id   INT         PRIMARY KEY,
    document_type VARCHAR(30) NOT NULL
                  CHECK (document_type IN ('DonationReceipt', 'VolunteerCertificate', 'TaxDocument')),
    created_date  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    content       TEXT,
    file_path     VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS DonationReceipts (
    document_id    INT         PRIMARY KEY REFERENCES Documents (document_id) ON DELETE CASCADE,
    donation_id    INT         NOT NULL REFERENCES Donations (donation_id)    ON DELETE CASCADE,
    receipt_number VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS VolunteerCertificates (
    document_id  INT           PRIMARY KEY REFERENCES Documents (document_id) ON DELETE CASCADE,
    volunteer_id INT           NOT NULL REFERENCES Users (user_id)            ON DELETE CASCADE,
    total_hours  NUMERIC(10,2) NOT NULL CHECK (total_hours >= 0),
    issue_date   DATE          NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE IF NOT EXISTS TaxDocuments (
    document_id              INT           PRIMARY KEY REFERENCES Documents (document_id) ON DELETE CASCADE,
    donor_id                 INT           NOT NULL REFERENCES Users (user_id)            ON DELETE CASCADE,
    tax_year                 INT           NOT NULL CHECK (tax_year BETWEEN 1900 AND 2100),
    total_eligible_donations NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (total_eligible_donations >= 0),
    UNIQUE (donor_id, tax_year)
);


-- Application Configuration

CREATE TABLE IF NOT EXISTS AppConfiguration (
    config_id                   INT          PRIMARY KEY DEFAULT 1 CHECK (config_id = 1),
    organization_name           VARCHAR(150),
    organization_email          VARCHAR(255),
    organization_address        VARCHAR(255),
    default_currency            VARCHAR(10)  NOT NULL DEFAULT 'USD',
    default_language            VARCHAR(10)  NOT NULL DEFAULT 'en',
    email_notifications_enabled BOOLEAN      NOT NULL DEFAULT TRUE,
    sms_notifications_enabled   BOOLEAN      NOT NULL DEFAULT TRUE,
    receipt_prefix              VARCHAR(20)  NOT NULL DEFAULT 'R-',
    tax_deductible_rate         NUMERIC(5,4) NOT NULL DEFAULT 0 CHECK (tax_deductible_rate BETWEEN 0 AND 1),
    reminder_hours_before_event INT          NOT NULL DEFAULT 24 CHECK (reminder_hours_before_event >= 0)
);

INSERT INTO AppConfiguration (config_id) VALUES (1) ON CONFLICT (config_id) DO NOTHING;
