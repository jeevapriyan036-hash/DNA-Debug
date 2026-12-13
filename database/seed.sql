-- DebugDNA Sample Seed Data (optional manual SQL seed; Spring DataSeeder also seeds demo data automatically)
USE debugdna;

-- Note: Replace password_hash with a real BCrypt hash or let Spring DataSeeder create the demo user on first startup.
INSERT IGNORE INTO users (id, name, email, password_hash, skill_level, preferred_topic)
VALUES (
    1,
    'Aarav Sharma',
    'demo@debugdna.dev',
    '$2a$10$7EqJtq98hPqEX7fNZaFWoO5r5Q1Q5f5Q5f5Q5f5Q5f5Q5f5Q5f5Q',
    'BEGINNER',
    'Loops, Arrays & String Equality'
);
