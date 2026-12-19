<?php
// Copy to config.php and set strong secrets. Never commit config.php.
return [
  'db' => ['dsn' => 'mysql:host=localhost;dbname=azadi;charset=utf8mb4', 'user' => 'DB_USER', 'pass' => 'CHANGE_ME'],
  'app_key' => 'REPLACE_WITH_AT_LEAST_32_RANDOM_BYTES',
  'telegram_bot_token' => '',
  'telegram_webhook_secret' => 'REPLACE_WITH_RANDOM_SECRET_32_CHARS',
  'telegram_admin_ids' => [],
  'session_name' => 'azadi_admin',
];
