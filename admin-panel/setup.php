<?php
declare(strict_types=1);

if (PHP_SAPI !== 'cli') {
    http_response_code(404);
    exit;
}

$configPath = __DIR__ . '/config.local.php';
if (is_file($configPath)) {
    fwrite(STDERR, "Admin is already configured. Delete config.local.php manually to reset it.\n");
    exit(1);
}

fwrite(STDOUT, "Admin username: ");
$username = trim((string) fgets(STDIN));
if ($username === '' || strlen($username) > 64) {
    fwrite(STDERR, "Username must be 1–64 characters.\n");
    exit(1);
}

fwrite(STDOUT, "Admin password (minimum 14 characters): ");
$canHide = DIRECTORY_SEPARATOR !== '\\' && function_exists('shell_exec');
if ($canHide) {
    shell_exec('stty -echo');
}
$password = rtrim((string) fgets(STDIN), "\r\n");
if ($canHide) {
    shell_exec('stty echo');
    fwrite(STDOUT, PHP_EOL);
}
if (strlen($password) < 14) {
    fwrite(STDERR, "Password must be at least 14 characters.\n");
    exit(1);
}

$configuration = [
    'username' => $username,
    'password_hash' => password_hash($password, PASSWORD_DEFAULT),
];
$source = "<?php\nreturn " . var_export($configuration, true) . ";\n";
if (file_put_contents($configPath, $source, LOCK_EX) === false) {
    fwrite(STDERR, "Cannot write config.local.php; check directory permissions.\n");
    exit(1);
}
chmod($configPath, 0600);
$dataDirectory = __DIR__ . '/data';
if (!is_dir($dataDirectory)) {
    mkdir($dataDirectory, 0700, true);
}
$contentFile = $dataDirectory . '/content.json';
if (!is_file($contentFile)) {
    file_put_contents($contentFile, json_encode([
        'notification' => ['enabled' => false, 'id' => '', 'title' => '', 'message' => '', 'link' => ''],
        'popup' => ['enabled' => false, 'id' => '', 'title' => '', 'message' => '', 'link' => '', 'intervalMinutes' => 120],
        'updatedAt' => gmdate(DATE_ATOM),
    ], JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES), LOCK_EX);
    chmod($contentFile, 0600);
}
fwrite(STDOUT, "Admin panel configured. Remove setup.php from the public directory now.\n");
