-- Vai trò nhân viên theo domain: PIM / CMS / Promotion / OMS / WMS / CS
INSERT INTO roles (name)
SELECT v.name
FROM (VALUES
    ('PIM_MANAGER'),
    ('CMS_MANAGER'),
    ('PROMOTION_MANAGER'),
    ('OMS_MANAGER'),
    ('WMS_MANAGER'),
    ('CS_MANAGER')
) AS v(name)
WHERE NOT EXISTS (SELECT 1 FROM roles r WHERE r.name = v.name);

-- Tài khoản demo cũ: CATALOG_MANAGER → PIM_MANAGER; ORDER_MANAGER → OMS_MANAGER
INSERT INTO user_roles (user_id, role_id)
SELECT ur.user_id, pim.id
FROM user_roles ur
JOIN roles old ON old.id = ur.role_id AND old.name = 'CATALOG_MANAGER'
JOIN roles pim ON pim.name = 'PIM_MANAGER'
WHERE NOT EXISTS (
    SELECT 1 FROM user_roles x WHERE x.user_id = ur.user_id AND x.role_id = pim.id
);

INSERT INTO user_roles (user_id, role_id)
SELECT ur.user_id, oms.id
FROM user_roles ur
JOIN roles old ON old.id = ur.role_id AND old.name = 'ORDER_MANAGER'
JOIN roles oms ON oms.name = 'OMS_MANAGER'
WHERE NOT EXISTS (
    SELECT 1 FROM user_roles x WHERE x.user_id = ur.user_id AND x.role_id = oms.id
);
