INSERT INTO app_permission(module, action)
VALUES ('users', 'manage_roles')
ON CONFLICT (module, action) DO NOTHING;

INSERT INTO role_permission(role_id, permission_id)
SELECT r.id, p.id
FROM app_role r
JOIN app_permission p ON p.module = 'users' AND p.action = 'manage_roles'
WHERE r.name = 'ADMIN'
ON CONFLICT DO NOTHING;
