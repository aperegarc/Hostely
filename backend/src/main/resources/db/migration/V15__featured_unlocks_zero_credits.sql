-- Featured showcase: free unlocks may spend 0 credits; ghost reports must allow that.
ALTER TABLE hostelry_reports DROP CONSTRAINT IF EXISTS hostelry_reports_credits_positive;
ALTER TABLE hostelry_reports
    ADD CONSTRAINT hostelry_reports_credits_non_negative CHECK (credits_spent >= 0);
