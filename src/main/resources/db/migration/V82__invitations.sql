-- Digital invitations (birthday, debut, wedding) sold at eventsrus.app/invitation.
-- The owner has no account: they manage the invitation through a secret edit_token link.
-- payment_status: UNPAID (preview only, public link hidden) -> SUBMITTED (screenshot sent, link live)
--                 -> VERIFIED, or HELD (admin could not confirm the payment, public link shows a "contact us" page).
CREATE TABLE invitations (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(120) NOT NULL UNIQUE,
    edit_token VARCHAR(64) NOT NULL UNIQUE,
    type VARCHAR(20) NOT NULL,
    title VARCHAR(160) NOT NULL,
    honoree_name VARCHAR(160),
    honoree_age INTEGER,
    theme VARCHAR(60),
    event_at TIMESTAMP WITH TIME ZONE NOT NULL,
    venue_name VARCHAR(200),
    venue_address VARCHAR(300),
    map_url VARCHAR(500),
    message TEXT,
    dress_code VARCHAR(160),
    music_key VARCHAR(60),
    expected_guests INTEGER,
    rsvp_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    rsvp_deadline DATE,
    owner_name VARCHAR(160) NOT NULL,
    owner_phone VARCHAR(40) NOT NULL,
    owner_email VARCHAR(200),
    cover_photo_url VARCHAR(500),
    photo_urls TEXT,
    details TEXT,
    payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
    payment_reference VARCHAR(80),
    payment_screenshot_url VARCHAR(500),
    payment_submitted_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_invitations_payment_status ON invitations (payment_status);
-- A payment reference number can be used for one invitation only (blocks reusing the same screenshot).
CREATE UNIQUE INDEX uq_invitations_payment_reference ON invitations (payment_reference) WHERE payment_reference IS NOT NULL;

CREATE TABLE invitation_rsvps (
    id BIGSERIAL PRIMARY KEY,
    invitation_id BIGINT NOT NULL REFERENCES invitations (id) ON DELETE CASCADE,
    token VARCHAR(40) NOT NULL UNIQUE,
    guest_name VARCHAR(160) NOT NULL,
    attending BOOLEAN NOT NULL,
    party_size INTEGER NOT NULL DEFAULT 1,
    message VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_invitation_rsvps_invitation ON invitation_rsvps (invitation_id);

-- Wedding gift registry. taken_by_rsvp_id stays private: guests only see "taken", the owner sees who.
CREATE TABLE invitation_gifts (
    id BIGSERIAL PRIMARY KEY,
    invitation_id BIGINT NOT NULL REFERENCES invitations (id) ON DELETE CASCADE,
    name VARCHAR(160) NOT NULL,
    note VARCHAR(300),
    link_url VARCHAR(500),
    taken_by_rsvp_id BIGINT REFERENCES invitation_rsvps (id) ON DELETE SET NULL,
    taken_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_invitation_gifts_invitation ON invitation_gifts (invitation_id);

-- Money gifts: several QR codes per invitation (GCash, Maya, a bank QR...).
CREATE TABLE invitation_gift_qrs (
    id BIGSERIAL PRIMARY KEY,
    invitation_id BIGINT NOT NULL REFERENCES invitations (id) ON DELETE CASCADE,
    label VARCHAR(80) NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_invitation_gift_qrs_invitation ON invitation_gift_qrs (invitation_id);
