#!/bin/sh
set -eu

mysql_user_sql=$(printf '%s' "$MYSQL_USER" | sed "s/'/''/g")
mysql_password_sql=$(printf '%s' "$MYSQL_PASSWORD" | sed "s/'/''/g")

mysql --protocol=socket -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS trade_user DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS trade_product DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS trade_order DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS trade_aftersale DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS trade_chat DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '${mysql_user_sql}'@'%' IDENTIFIED BY '${mysql_password_sql}';
GRANT ALL PRIVILEGES ON trade_user.* TO '${mysql_user_sql}'@'%';
GRANT ALL PRIVILEGES ON trade_product.* TO '${mysql_user_sql}'@'%';
GRANT ALL PRIVILEGES ON trade_order.* TO '${mysql_user_sql}'@'%';
GRANT ALL PRIVILEGES ON trade_aftersale.* TO '${mysql_user_sql}'@'%';
GRANT ALL PRIVILEGES ON trade_chat.* TO '${mysql_user_sql}'@'%';
FLUSH PRIVILEGES;
SQL
