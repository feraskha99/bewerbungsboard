CREATE TABLE IF NOT EXISTS applications (
    id UUID PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    company VARCHAR(100) NOT NULL,
    title VARCHAR(120) NOT NULL,
    location VARCHAR(100) NOT NULL,
    stage VARCHAR(12) NOT NULL CHECK (stage IN ('SAVED', 'APPLIED', 'INTERVIEW', 'OFFER', 'CLOSED')),
    applied_on DATE,
    interview_at TIMESTAMP WITH TIME ZONE,
    url VARCHAR(1024) NOT NULL,
    notes VARCHAR(3000) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT interview_slot UNIQUE (interview_at),
    CONSTRAINT interview_stage CHECK ((stage = 'INTERVIEW') = (interview_at IS NOT NULL))
);
