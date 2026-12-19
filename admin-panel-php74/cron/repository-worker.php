<?php
// PHP 7.4 cron entry: safe queue monitor. Fetch/parser integration is intentionally
// separate; do not fetch arbitrary URLs until SSRF/IP and content-size checks are added.
declare(strict_types=1);
$c=require dirname(__DIR__).'/config.php';
$db=new PDO($c['db']['dsn'],$c['db']['user'],$c['db']['pass'],[PDO::ATTR_ERRMODE=>PDO::ERRMODE_EXCEPTION]);
$enabled=$db->query("SELECT setting_value FROM settings WHERE setting_key='repository_refresh_enabled'")->fetchColumn();
if($enabled==='0'){echo "repository refresh disabled\n";exit;}
$rows=$db->query("SELECT id,name,url FROM repositories WHERE is_active=1 AND auto_refresh=1 AND (last_refreshed_at IS NULL OR last_refreshed_at <= DATE_SUB(NOW(), INTERVAL refresh_minutes MINUTE)) ORDER BY id LIMIT 20")->fetchAll(PDO::FETCH_ASSOC);
foreach($rows as $r){$q=$db->prepare("UPDATE repositories SET last_status='needs_fetcher',last_error='Fetcher/parser not configured; no remote content downloaded' WHERE id=?");$q->execute([$r['id']]);echo 'Repository #'.$r['id']." queued for fetcher integration\n";}
