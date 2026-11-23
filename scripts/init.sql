-- Carga inicial dos planos disponíveis no Finance DB
INSERT INTO plans (id, code, name, monthly_price, allows_analytics)
VALUES (1, 'FREE', 'Plano Gratuito', 0.00, false)
ON CONFLICT (id) DO NOTHING;

INSERT INTO plans (id, code, name, monthly_price, allows_analytics)
VALUES (2, 'PRO', 'Plano Profissional PRO', 29.90, true)
ON CONFLICT (id) DO NOTHING;

SELECT setval('plans_id_seq', (SELECT MAX(id) FROM plans));