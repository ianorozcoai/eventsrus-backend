-- One row per browser that opened the invitation wizard, so the admin can see where people drop off, including
-- the ones who leave before the Google sign-in (they have no account and no draft). visitor_id is a random id the
-- browser keeps; only the title is kept, never a phone number or email.
CREATE TABLE invitation_visits (
    id BIGSERIAL PRIMARY KEY,
    visitor_id VARCHAR(40) NOT NULL UNIQUE,
    type VARCHAR(20),
    title VARCHAR(160),
    furthest_step INTEGER NOT NULL DEFAULT 0,
    gate_shown BOOLEAN NOT NULL DEFAULT FALSE,
    signed_in BOOLEAN NOT NULL DEFAULT FALSE,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    invitation_slug VARCHAR(80),
    country VARCHAR(2),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_invitation_visits_updated ON invitation_visits (updated_at DESC);
