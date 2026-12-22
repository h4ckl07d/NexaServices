-- Synthetic lab seed. The base Docker Compose stack includes db/dev-seed in
-- spring.flyway.locations so every fresh deployment starts with demo data.
-- IDs and unique references are stable; reruns never reset a password or otherwise
-- overwrite a record after its first insert.
WITH seed_users(id, email, password_hash, first_name, last_name) AS (
    VALUES
        ('10000000-0000-4000-8000-000000000001'::uuid, 'amina.yusuf@customers.example.test', '$2a$10$2qROVsVJTZyh8O3xet7Sb.GzWpasC.qhtaXKwrGUKTu1iB0DyrZpu', 'Amina', 'Yusuf'),
        ('10000000-0000-4000-8000-000000000002'::uuid, 'chidi.okafor@customers.example.test', '$2a$10$2qROVsVJTZyh8O3xet7Sb.GzWpasC.qhtaXKwrGUKTu1iB0DyrZpu', 'Chidi', 'Okafor'),
        ('10000000-0000-4000-8000-000000000003'::uuid, 'zainab.bello@customers.example.test', '$2a$10$2qROVsVJTZyh8O3xet7Sb.GzWpasC.qhtaXKwrGUKTu1iB0DyrZpu', 'Zainab', 'Bello'),
        ('20000000-0000-4000-8000-000000000001'::uuid, 'tomi.adebayo@agents.example.test', '$2a$10$2qROVsVJTZyh8O3xet7Sb.GzWpasC.qhtaXKwrGUKTu1iB0DyrZpu', 'Tomi', 'Adebayo'),
        ('20000000-0000-4000-8000-000000000002'::uuid, 'bisi.okon@agents.example.test', '$2a$10$2qROVsVJTZyh8O3xet7Sb.GzWpasC.qhtaXKwrGUKTu1iB0DyrZpu', 'Bisi', 'Okon'),
        ('30000000-0000-4000-8000-000000000001'::uuid, 'nexa.admin@example.test', '$2a$10$2qROVsVJTZyh8O3xet7Sb.GzWpasC.qhtaXKwrGUKTu1iB0DyrZpu', 'Nexa', 'Administrator')
)
INSERT INTO users (id, email, password_hash, first_name, last_name)
SELECT id, email, password_hash, first_name, last_name FROM seed_users
ON CONFLICT (id) DO NOTHING;

WITH seed_roles(email, role_name) AS (
    VALUES
        ('amina.yusuf@customers.example.test', 'CUSTOMER'),
        ('chidi.okafor@customers.example.test', 'CUSTOMER'),
        ('zainab.bello@customers.example.test', 'CUSTOMER'),
        ('tomi.adebayo@agents.example.test', 'SUPPORT_AGENT'),
        ('bisi.okon@agents.example.test', 'SUPPORT_AGENT'),
        ('nexa.admin@example.test', 'ADMIN')
)
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM seed_roles s
JOIN users u ON u.email = s.email
JOIN roles r ON r.name = s.role_name
ON CONFLICT DO NOTHING;

WITH seed_invoices(id, owner_email, reference, description, amount, status, issued_at, due_at) AS (
    VALUES
        ('40000000-0000-4000-8000-000000000001'::uuid, 'amina.yusuf@customers.example.test', 'DEMO-AMINA-001', 'Security awareness workshop', 125000.00::numeric, 'PAID', DATE '2026-01-05', DATE '2026-02-04'),
        ('40000000-0000-4000-8000-000000000002'::uuid, 'amina.yusuf@customers.example.test', 'DEMO-AMINA-002', 'Incident response retainer', 85000.00::numeric, 'ISSUED', DATE '2026-02-10', DATE '2026-03-12'),
        ('40000000-0000-4000-8000-000000000003'::uuid, 'amina.yusuf@customers.example.test', 'DEMO-AMINA-003', 'Endpoint review', 45000.00::numeric, 'DRAFT', NULL::date, NULL::date),
        ('40000000-0000-4000-8000-000000000004'::uuid, 'chidi.okafor@customers.example.test', 'DEMO-CHIDI-001', 'Cloud configuration review', 210000.00::numeric, 'PAID', DATE '2026-01-08', DATE '2026-02-07'),
        ('40000000-0000-4000-8000-000000000005'::uuid, 'chidi.okafor@customers.example.test', 'DEMO-CHIDI-002', 'Managed monitoring', 175000.00::numeric, 'OVERDUE', DATE '2026-01-15', DATE '2026-02-14'),
        ('40000000-0000-4000-8000-000000000006'::uuid, 'chidi.okafor@customers.example.test', 'DEMO-CHIDI-003', 'Phishing simulation', 60000.00::numeric, 'ISSUED', DATE '2026-02-01', DATE '2026-03-03'),
        ('40000000-0000-4000-8000-000000000007'::uuid, 'zainab.bello@customers.example.test', 'DEMO-ZAINAB-001', 'Application security assessment', 320000.00::numeric, 'ISSUED', DATE '2026-01-20', DATE '2026-02-19'),
        ('40000000-0000-4000-8000-000000000008'::uuid, 'zainab.bello@customers.example.test', 'DEMO-ZAINAB-002', 'Staff security training', 95000.00::numeric, 'PAID', DATE '2026-01-12', DATE '2026-02-11'),
        ('40000000-0000-4000-8000-000000000009'::uuid, 'zainab.bello@customers.example.test', 'DEMO-ZAINAB-003', 'Policy review', 40000.00::numeric, 'DRAFT', NULL::date, NULL::date)
)
INSERT INTO invoices (id, owner_id, reference, description, amount, status, issued_at, due_at)
SELECT s.id, u.id, s.reference, s.description, s.amount, s.status, s.issued_at, s.due_at
FROM seed_invoices s JOIN users u ON u.email = s.owner_email
ON CONFLICT (id) DO NOTHING;

WITH seed_documents(id, owner_email, display_name, storage_path, mime_type, file_size) AS (
    VALUES
        ('50000000-0000-4000-8000-000000000001'::uuid, 'amina.yusuf@customers.example.test', 'Security assessment summary', 'seed-50000000-0000-4000-8000-000000000001.pdf', 'application/pdf', 184320::bigint),
        ('50000000-0000-4000-8000-000000000002'::uuid, 'amina.yusuf@customers.example.test', 'Training completion record', 'seed-50000000-0000-4000-8000-000000000002.pdf', 'application/pdf', 97280::bigint),
        ('50000000-0000-4000-8000-000000000003'::uuid, 'chidi.okafor@customers.example.test', 'Cloud review report', 'seed-50000000-0000-4000-8000-000000000003.pdf', 'application/pdf', 245760::bigint),
        ('50000000-0000-4000-8000-000000000004'::uuid, 'chidi.okafor@customers.example.test', 'Monitoring agreement', 'seed-50000000-0000-4000-8000-000000000004.pdf', 'application/pdf', 81920::bigint),
        ('50000000-0000-4000-8000-000000000005'::uuid, 'zainab.bello@customers.example.test', 'Application assessment report', 'seed-50000000-0000-4000-8000-000000000005.pdf', 'application/pdf', 307200::bigint),
        ('50000000-0000-4000-8000-000000000006'::uuid, 'zainab.bello@customers.example.test', 'Security policy draft', 'seed-50000000-0000-4000-8000-000000000006.pdf', 'application/pdf', 112640::bigint)
)
INSERT INTO documents (id, owner_id, display_name, storage_path, mime_type, file_size)
SELECT s.id, u.id, s.display_name, s.storage_path, s.mime_type, s.file_size
FROM seed_documents s JOIN users u ON u.email = s.owner_email
ON CONFLICT (id) DO UPDATE SET
    display_name = EXCLUDED.display_name,
    storage_path = EXCLUDED.storage_path,
    mime_type = EXCLUDED.mime_type,
    file_size = EXCLUDED.file_size;

WITH seed_tickets(id, customer_email, agent_email, subject, status) AS (
    VALUES
        ('60000000-0000-4000-8000-000000000001'::uuid, 'amina.yusuf@customers.example.test', 'tomi.adebayo@agents.example.test', 'Question about assessment findings', 'IN_PROGRESS'),
        ('60000000-0000-4000-8000-000000000002'::uuid, 'amina.yusuf@customers.example.test', 'bisi.okon@agents.example.test', 'Schedule a follow-up session', 'OPEN'),
        ('60000000-0000-4000-8000-000000000003'::uuid, 'chidi.okafor@customers.example.test', 'bisi.okon@agents.example.test', 'Clarify cloud review scope', 'RESOLVED'),
        ('60000000-0000-4000-8000-000000000004'::uuid, 'chidi.okafor@customers.example.test', 'tomi.adebayo@agents.example.test', 'Monitoring dashboard access', 'IN_PROGRESS'),
        ('60000000-0000-4000-8000-000000000005'::uuid, 'zainab.bello@customers.example.test', 'tomi.adebayo@agents.example.test', 'Assessment delivery timeline', 'OPEN'),
        ('60000000-0000-4000-8000-000000000006'::uuid, 'zainab.bello@customers.example.test', 'bisi.okon@agents.example.test', 'Request policy review feedback', 'CLOSED')
)
INSERT INTO support_tickets (id, customer_id, agent_id, subject, status)
SELECT s.id, c.id, a.id, s.subject, s.status
FROM seed_tickets s
JOIN users c ON c.email = s.customer_email
JOIN users a ON a.email = s.agent_email
ON CONFLICT (id) DO NOTHING;

WITH seed_messages(id, ticket_id, author_email, body, created_at) AS (
    VALUES
        ('70000000-0000-4000-8000-000000000001'::uuid, '60000000-0000-4000-8000-000000000001'::uuid, 'amina.yusuf@customers.example.test', 'Could you clarify the priority listed in the assessment summary?', TIMESTAMPTZ '2026-02-12 09:00:00+00'),
        ('70000000-0000-4000-8000-000000000002'::uuid, '60000000-0000-4000-8000-000000000001'::uuid, 'tomi.adebayo@agents.example.test', 'I will prepare the supporting notes for that finding.', TIMESTAMPTZ '2026-02-12 10:15:00+00'),
        ('70000000-0000-4000-8000-000000000003'::uuid, '60000000-0000-4000-8000-000000000002'::uuid, 'amina.yusuf@customers.example.test', 'Please share available times for a follow-up session.', TIMESTAMPTZ '2026-02-13 11:00:00+00'),
        ('70000000-0000-4000-8000-000000000004'::uuid, '60000000-0000-4000-8000-000000000002'::uuid, 'bisi.okon@agents.example.test', 'I will send a list of available times shortly.', TIMESTAMPTZ '2026-02-13 12:00:00+00'),
        ('70000000-0000-4000-8000-000000000005'::uuid, '60000000-0000-4000-8000-000000000003'::uuid, 'chidi.okafor@customers.example.test', 'Which environments were included in the review?', TIMESTAMPTZ '2026-02-14 08:30:00+00'),
        ('70000000-0000-4000-8000-000000000006'::uuid, '60000000-0000-4000-8000-000000000003'::uuid, 'bisi.okon@agents.example.test', 'The review covered the staging and production configurations.', TIMESTAMPTZ '2026-02-14 09:20:00+00'),
        ('70000000-0000-4000-8000-000000000007'::uuid, '60000000-0000-4000-8000-000000000004'::uuid, 'chidi.okafor@customers.example.test', 'Our monitoring dashboard invitation has not arrived.', TIMESTAMPTZ '2026-02-15 13:10:00+00'),
        ('70000000-0000-4000-8000-000000000008'::uuid, '60000000-0000-4000-8000-000000000004'::uuid, 'tomi.adebayo@agents.example.test', 'I have reissued the invitation to your account email.', TIMESTAMPTZ '2026-02-15 13:45:00+00'),
        ('70000000-0000-4000-8000-000000000009'::uuid, '60000000-0000-4000-8000-000000000005'::uuid, 'zainab.bello@customers.example.test', 'Can you confirm the expected report delivery date?', TIMESTAMPTZ '2026-02-16 14:00:00+00'),
        ('70000000-0000-4000-8000-000000000010'::uuid, '60000000-0000-4000-8000-000000000005'::uuid, 'tomi.adebayo@agents.example.test', 'The current target date is the end of this month.', TIMESTAMPTZ '2026-02-16 15:00:00+00'),
        ('70000000-0000-4000-8000-000000000011'::uuid, '60000000-0000-4000-8000-000000000006'::uuid, 'zainab.bello@customers.example.test', 'I have added the requested policy context to the ticket.', TIMESTAMPTZ '2026-02-17 09:00:00+00'),
        ('70000000-0000-4000-8000-000000000012'::uuid, '60000000-0000-4000-8000-000000000006'::uuid, 'bisi.okon@agents.example.test', 'Feedback has been provided and this request is complete.', TIMESTAMPTZ '2026-02-17 10:00:00+00')
)
INSERT INTO ticket_messages (id, ticket_id, author_id, body, created_at)
SELECT s.id, s.ticket_id, u.id, s.body, s.created_at
FROM seed_messages s JOIN users u ON u.email = s.author_email
ON CONFLICT (id) DO NOTHING;
