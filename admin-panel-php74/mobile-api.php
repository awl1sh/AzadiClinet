<?php
declare(strict_types=1);
/** Read-only Android API for AzadiClient. PHP 7.4 + MySQL. */
$c=require __DIR__.'/config.php';
header('Content-Type: application/json; charset=utf-8'); header('Cache-Control: no-store'); header('X-Content-Type-Options: nosniff');
$key=(string)($c['app_key']??''); $given=(string)($_SERVER['HTTP_X_APP_KEY']??'');
if($key===''||strlen($key)<32||!hash_equals($key,$given)){http_response_code(401);echo json_encode(['error'=>'unauthorized']);exit;}
try{$db=new PDO($c['db']['dsn'],$c['db']['user'],$c['db']['pass'],[PDO::ATTR_ERRMODE=>PDO::ERRMODE_EXCEPTION,PDO::ATTR_DEFAULT_FETCH_MODE=>PDO::FETCH_ASSOC]);
$type=$_GET['type']??'bootstrap';
if($type==='messages'){$q=$db->query("SELECT id,title,body,kind,target,action_url,created_at FROM app_messages WHERE is_active=1 AND (starts_at IS NULL OR starts_at<=NOW()) AND (ends_at IS NULL OR ends_at>NOW()) ORDER BY id DESC LIMIT 50");echo json_encode(['ok'=>true,'items'=>$q->fetchAll()],JSON_UNESCAPED_UNICODE|JSON_UNESCAPED_SLASHES);exit;}
if($type==='repositories'){$q=$db->query("SELECT r.id,r.name,r.format,r.last_status,r.imported_count,r.last_refreshed_at,c.id AS category_id,c.name AS category FROM repositories r LEFT JOIN categories c ON c.id=r.category_id WHERE r.is_active=1 ORDER BY c.sort_order ASC,r.name ASC");echo json_encode(['ok'=>true,'items'=>$q->fetchAll()],JSON_UNESCAPED_UNICODE|JSON_UNESCAPED_SLASHES);exit;}
if($type==='configs'){$limit=max(1,min(200,(int)($_GET['limit']??100)));$offset=max(0,min(100000,(int)($_GET['offset']??0)));$q=$db->query("SELECT x.id,x.name,x.protocol,x.server_host,x.server_port,x.config_uri,x.category_id,COALESCE(c.name,'عمومی') AS category,COALESCE(r.name,'') AS repository FROM configs x LEFT JOIN categories c ON c.id=x.category_id LEFT JOIN repositories r ON r.id=x.repository_id WHERE x.is_active=1 AND x.status='approved' ORDER BY c.sort_order ASC,x.protocol ASC,x.id DESC LIMIT ".$limit." OFFSET ".$offset);echo json_encode(['ok'=>true,'items'=>$q->fetchAll()],JSON_UNESCAPED_UNICODE|JSON_UNESCAPED_SLASHES);exit;}
if($type==='bootstrap'){$s=$db->query("SELECT setting_key,setting_value FROM settings WHERE setting_key IN ('maintenance_mode','telegram_channel')")->fetchAll();echo json_encode(['ok'=>true,'settings'=>$s],JSON_UNESCAPED_UNICODE);exit;}
http_response_code(404);echo json_encode(['error'=>'not_found']);
}catch(Throwable $e){http_response_code(500);echo json_encode(['error'=>'server_error']);}