<?php
declare(strict_types=1);

const CONTENT_FILE = __DIR__ . '/data/content.json';

function admin_config(): array
{
    $file = __DIR__ . '/config.local.php';
    if (!is_file($file)) {
        http_response_code(503);
        exit('Admin panel is not configured. Run setup.php from the hosting terminal.');
    }

    $config = require $file;
    if (!is_array($config) || empty($config['password_hash'])) {
        http_response_code(503);
        exit('Admin panel configuration is incomplete.');
    }
    return $config;
}

function start_admin_session(): void
{
    if (session_status() === PHP_SESSION_ACTIVE) {
        return;
    }
    session_name('azadi_admin');
    session_set_cookie_params([
        'lifetime' => 0,
        'path' => '/',
        'secure' => true,
        'httponly' => true,
        'samesite' => 'Strict',
    ]);
    session_start();
}

function default_content(): array
{
    return [
        'notification' => [
            'enabled' => false,
            'id' => '',
            'title' => '',
            'message' => '',
            'link' => '',
        ],
        'popup' => [
            'enabled' => false,
            'id' => '',
            'title' => '',
            'message' => '',
            'link' => '',
            'intervalMinutes' => 120,
        ],
        'updatedAt' => gmdate(DATE_ATOM),
    ];
}

function read_content(): array
{
    if (!is_file(CONTENT_FILE)) {
        return default_content();
    }
    $json = file_get_contents(CONTENT_FILE);
    $decoded = is_string($json) ? json_decode($json, true) : null;
    if (!is_array($decoded)) {
        return default_content();
    }
    $defaults = default_content();
    return array_replace_recursive($defaults, $decoded);
}

function write_content(array $content): void
{
    $directory = dirname(CONTENT_FILE);
    if (!is_dir($directory) && !mkdir($directory, 0700, true) && !is_dir($directory)) {
        throw new RuntimeException('Cannot create content storage directory.');
    }
    $temporary = CONTENT_FILE . '.' . bin2hex(random_bytes(8)) . '.tmp';
    $json = json_encode($content, JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    if (!is_string($json) || file_put_contents($temporary, $json, LOCK_EX) === false
        || !rename($temporary, CONTENT_FILE)) {
        @unlink($temporary);
        throw new RuntimeException('Cannot save content. Check hosting file permissions.');
    }
    @chmod(CONTENT_FILE, 0600);
}

function clean_text(string $value, int $maxLength): string
{
    $value = trim($value);
    if (preg_match_all('/./us', $value, $characters) === false
        || count($characters[0]) > $maxLength) {
        throw new InvalidArgumentException('A text field is too long.');
    }
    return $value;
}

function clean_https_url(string $value): string
{
    $value = trim($value);
    if ($value === '') {
        return '';
    }
    if (strlen($value) > 2048 || filter_var($value, FILTER_VALIDATE_URL) === false
        || strtolower((string) parse_url($value, PHP_URL_SCHEME)) !== 'https') {
        throw new InvalidArgumentException('Links must be valid HTTPS URLs.');
    }
    return $value;
}

function csrf_token(): string
{
    if (empty($_SESSION['csrf'])) {
        $_SESSION['csrf'] = bin2hex(random_bytes(32));
    }
    return (string) $_SESSION['csrf'];
}

function require_admin(): void
{
    if (empty($_SESSION['admin_authenticated'])) {
        http_response_code(401);
        exit('Unauthorized');
    }
}

function escape_html(string $value): string
{
    return htmlspecialchars($value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}
