-- Business was 199 EUR for 100 credits (1.99/credit), dearer per credit than Growth (99 EUR / 50 = 1.98).
-- Volume must be cheaper: 179 EUR -> 1.79/credit.
UPDATE credit_packages SET price_cents = 17900 WHERE name = 'Business' AND price_cents = 19900;
