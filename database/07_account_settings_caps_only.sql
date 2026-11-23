-- Snap & Pack: step 7. Run this once, as an administrator, with the SnapAndPack database selected,
-- after 06_mfa_and_email_confirmation.sql. It is safe for a database that already holds data.
-- Like 06, it gives the website's login its permissions on the new table itself (see the end).
--
-- It adds:
--   * users.phone, avatar, theme, notify_*   contact number, profile photo, look and message settings
--   * delivery_addresses                     saved delivery locations
--   * the IN_TRANSIT order status
-- and, because the shop now sells caps only:
--   * deletes every bag product (orders already placed keep their own copy of the name and price)
--   * allows only the "Cap" category from now on
--   * clears site text that still talks about bags, so the new caps wording is shown

-- ---- account settings ----
ALTER TABLE users ADD phone NVARCHAR(30) NULL;
ALTER TABLE users ADD avatar NVARCHAR(300) NULL;
ALTER TABLE users ADD theme NVARCHAR(10) NOT NULL DEFAULT 'system';
ALTER TABLE users ADD notify_email BIT NOT NULL DEFAULT 1;
ALTER TABLE users ADD notify_sms BIT NOT NULL DEFAULT 1;
ALTER TABLE users ADD notify_whatsapp BIT NOT NULL DEFAULT 1;
ALTER TABLE users ADD CONSTRAINT ck_users_theme CHECK (theme IN ('light', 'dark', 'system'));
ALTER TABLE users ADD CONSTRAINT ck_users_phone CHECK (phone IS NULL OR (phone <> '' AND phone NOT LIKE '%[^0-9 +]%'));
ALTER TABLE users ADD CONSTRAINT ck_users_avatar CHECK (avatar IS NULL OR avatar LIKE 'uploads/avatars/%');

CREATE TABLE delivery_addresses (
    id         BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    user_id    BIGINT        NOT NULL,
    label      NVARCHAR(50)  NOT NULL,
    address    NVARCHAR(500) NOT NULL,
    is_default BIT           NOT NULL,
    created_at DATETIME2     NOT NULL,
    CONSTRAINT fk_delivery_addresses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_delivery_addresses_label CHECK (label <> ''),
    CONSTRAINT ck_delivery_addresses_address CHECK (address <> '')
);
CREATE INDEX ix_delivery_addresses_user ON delivery_addresses (user_id);

-- ---- order status: In transit ----
ALTER TABLE orders DROP CONSTRAINT ck_orders_status;
ALTER TABLE orders ADD CONSTRAINT ck_orders_status
    CHECK (status IN ('PENDING', 'SHIPPED', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED'));

-- ---- caps only ----
DELETE FROM products WHERE category <> 'Cap';
ALTER TABLE products DROP CONSTRAINT ck_products_category;
ALTER TABLE products ADD CONSTRAINT ck_products_category CHECK (category = 'Cap');
DELETE FROM site_settings
WHERE setting_key IN ('tagline', 'hero_title', 'hero_text', 'footer_about', 'announcement')
  AND (LOWER(setting_value) LIKE '%bag%' OR LOWER(setting_value) LIKE '%carry it well%');

-- ==== PERMISSIONS (SQL Server) ====
GO
-- Gives the website's login what it needs on the new table. It finds the database user that belongs
-- to the login clearance_app, and also shop_app_role if script 04 created it. If your backend signs in
-- with another login, change the name on the next line. A login that is a sysadmin (such as sa)
-- needs nothing here, and the WARNING it prints can be ignored.
DECLARE @login sysname = N'clearance_app';
DECLARE @user sysname;
SELECT @user = dp.name
FROM sys.database_principals AS dp
JOIN sys.server_principals AS sp ON sp.sid = dp.sid
WHERE sp.name = @login;

DECLARE @grants nvarchar(max) = N'GRANT SELECT, INSERT, UPDATE, DELETE ON dbo.delivery_addresses TO {who};';
DECLARE @sql nvarchar(max);

IF @user IS NULL
    PRINT 'WARNING: the login ' + @login + ' has no user in this database, so no permissions were given to it.';
ELSE
BEGIN
    SET @sql = REPLACE(@grants, N'{who}', QUOTENAME(@user));
    EXEC (@sql);
    PRINT 'Permissions on the new table given to ' + @user + '.';
END

IF DATABASE_PRINCIPAL_ID('shop_app_role') IS NOT NULL
BEGIN
    SET @sql = REPLACE(@grants, N'{who}', N'[shop_app_role]');
    EXEC (@sql);
    PRINT 'Permissions on the new table given to shop_app_role.';
END
GO
