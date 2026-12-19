<?php
declare(strict_types=1);
$c=require __DIR__.'/config.php';
$secret=(string)($c['telegram_webhook_secret']??'');
if($secret===''||!hash_equals($secret,(string)($_SERVER['HTTP_X_TELEGRAM_BOT_API_SECRET_TOKEN']??''))){http_response_code(403);exit;}
$admins=array_map('strval',$c['telegram_admin_ids']??[]);$token=(string)($c['telegram_bot_token']??'');if($token==='')exit;
try{$db=new PDO($c['db']['dsn'],$c['db']['user'],$c['db']['pass'],[PDO::ATTR_ERRMODE=>PDO::ERRMODE_EXCEPTION]);}catch(Throwable $e){http_response_code(500);exit;}
$u=json_decode(file_get_contents('php://input'),true);$m=$u['message']??[];$uid=(string)($m['from']['id']??'');$chat=$m['chat']['id']??null;$cmd=trim((string)($m['text']??''));if(!$chat||!in_array($uid,$admins,true)){http_response_code(200);exit('ok');}
function say($token,$chat,$text){$ch=curl_init('https://api.telegram.org/bot'.$token.'/sendMessage');curl_setopt_array($ch,[CURLOPT_POST=>true,CURLOPT_POSTFIELDS=>['chat_id'=>$chat,'text'=>$text],CURLOPT_RETURNTRANSFER=>true,CURLOPT_CONNECTTIMEOUT=>5,CURLOPT_TIMEOUT=>12]);curl_exec($ch);curl_close($ch);}
try{
if($cmd==='/start'||$cmd==='/help')$reply="پنل AzadiClient\n/stats آمار\n/repos مخزن‌ها\n/refresh قرار دادن مخزن‌ها در صف بروزرسانی\n/broadcast متن پیام درون‌برنامه‌ای";
elseif($cmd==='/stats'){$a=(int)$db->query("SELECT COUNT(*) FROM configs WHERE status='approved'")->fetchColumn();$r=(int)$db->query("SELECT COUNT(*) FROM repositories WHERE is_active=1")->fetchColumn();$reply="کانفیگ تأییدشده: $a\nمخزن فعال: $r";}
elseif($cmd==='/repos'){$rows=$db->query('SELECT id,name,is_active,last_status FROM repositories ORDER BY id DESC LIMIT 20')->fetchAll(PDO::FETCH_ASSOC);$reply=$rows?implode("\n",array_map(function($x){return '#'.$x['id'].' '.$x['name'].' | '.($x['is_active']?'فعال':'خاموش').' | '.$x['last_status'];},$rows)):'مخزنی وجود ندارد';}
elseif($cmd==='/refresh'){$n=$db->exec("UPDATE repositories SET last_status='queued',last_error='در صف بروزرسانی توسط ربات' WHERE is_active=1");$reply="درخواست بروزرسانی برای $n مخزن ثبت شد. اجرای واقعی نیازمند worker زمان‌بندی‌شده است.";}
elseif(strpos($cmd,'/broadcast ')===0){$body=trim(substr($cmd,11));if($body==='')throw new RuntimeException('متن پیام خالی است');$q=$db->prepare("INSERT INTO app_messages(title,body,kind,created_by) VALUES(?,?,'notice',NULL)");$q->execute(['پیام مدیر تلگرام',$body]);$reply='پیام در فید اپ ثبت شد.';}
else $reply='دستور ناشناخته؛ /help';
$q=$db->prepare('INSERT INTO audit_logs(admin_id,action,details,ip) VALUES(NULL,?,?,?)');$q->execute(['telegram:'.$uid,substr($cmd,0,500),'telegram']);say($token,$chat,$reply);
}catch(Throwable $e){say($token,$chat,'خطا در اجرای دستور.');}
http_response_code(200);echo 'ok';
