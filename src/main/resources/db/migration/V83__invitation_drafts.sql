-- Work in progress on a digital invitation, saved against a signed-in (Google) account so the buyer can leave after
-- step 2 and carry on later from any device. state is the creator's answers as JSON; invitation_token is filled once
-- the invitation has been published, so the dashboard can link to it.
CREATE TABLE invitation_drafts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL,
    title VARCHAR(160),
    step INTEGER NOT NULL DEFAULT 0,
    state TEXT NOT NULL,
    invitation_token VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_invitation_drafts_user ON invitation_drafts (user_id, updated_at DESC);
