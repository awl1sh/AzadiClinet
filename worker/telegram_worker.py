import asyncio
import hashlib
import json
import os
import sqlite3
from dataclasses import dataclass
from datetime import datetime, timezone
from typing import List, Optional, Protocol

from extractor import extract_configs_from_text


@dataclass
class ChannelMessage:
    message_id: int
    text: str
    message_date: Optional[str]
    edit_date: Optional[str]


@dataclass
class ChannelFetchResult:
    title: str
    channel_tg_id: Optional[int]
    messages: List[ChannelMessage]
    error: Optional[str] = None
    wait_seconds: int = 0


class ChannelFetcher(Protocol):
    async def fetch_history_page(
        self, username: str, max_id: int, limit: int
    ) -> ChannelFetchResult: ...

    async def fetch_new_and_edited(
        self, username: str, min_id: int, limit: int
    ) -> ChannelFetchResult: ...


def utc_now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S")


class SyncEngine:
    def __init__(self, db: sqlite3.Connection, fetcher: ChannelFetcher):
        self.db = db
        self.fetcher = fetcher
        self.db.row_factory = sqlite3.Row

    def get_setting(self, key: str, fallback: str) -> str:
        row = self.db.execute("SELECT value FROM app_settings WHERE key = ?", (key,)).fetchone()
        return row["value"] if row else fallback

    def log(self, level: str, channel_username: str, message: str) -> None:
        self.db.execute(
            "INSERT INTO worker_logs (level, channel_username, message) VALUES (?, ?, ?)",
            (level, channel_username, message[:500]),
        )
        self.db.commit()

    def _ensure_source(self, username: str) -> int:
        row = self.db.execute(
            "SELECT id FROM config_sources WHERE identifier = ?", (username,)
        ).fetchone()
        if row:
            return int(row["id"])
        cur = self.db.execute(
            "INSERT INTO config_sources (name, source_type, identifier) VALUES (?, 'telegram', ?)",
            (f"@{username}", username),
        )
        return int(cur.lastrowid)

    def _process_messages(self, channel_id: int, username: str, source_id: int, messages: List[ChannelMessage]) -> int:
        auto_publish = self.get_setting("auto_publish", "false").lower() == "true"
        extracted_total = 0

        for msg in messages:
            text_hash = hashlib.sha256((msg.text or "").encode("utf-8")).hexdigest()
            existing_msg = self.db.execute(
                "SELECT id, text_hash FROM telegram_messages WHERE channel_id = ? AND message_id = ?",
                (channel_id, msg.message_id),
            ).fetchone()

            if existing_msg and existing_msg["text_hash"] == text_hash:
                continue

            configs = extract_configs_from_text(msg.text or "")
            valid_count = 0

            for cfg in configs:
                if not cfg.is_valid:
                    # Do not publish invalid configs; log structural issue safely
                    continue
                valid_count += 1
                existing_cfg = self.db.execute(
                    "SELECT id, raw_config, change_history FROM configs WHERE normalized_hash = ?",
                    (cfg.normalized_hash,),
                ).fetchone()

                initial_status = "approved" if auto_publish else "pending"
                approved_at = utc_now() if auto_publish else None

                if existing_cfg:
                    if existing_cfg["raw_config"] != cfg.raw_config:
                        history = json.loads(existing_cfg["change_history"] or "[]")
                        history.append({"at": utc_now(), "channel": username, "message_id": msg.message_id})
                        self.db.execute(
                            """
                            UPDATE configs
                            SET raw_config = ?, name = ?, country = ?, expires_at = ?,
                                change_history = ?, updated_at = datetime('now')
                            WHERE id = ?
                            """,
                            (
                                cfg.raw_config,
                                cfg.name,
                                cfg.country,
                                cfg.expires_at,
                                json.dumps(history[-10:]),
                                existing_cfg["id"],
                            ),
                        )
                else:
                    self.db.execute(
                        """
                        INSERT INTO configs (
                            normalized_hash, raw_config, protocol, name, country, host, port,
                            source_id, channel_id, message_id, status, is_valid, expires_at, approved_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?)
                        """,
                        (
                            cfg.normalized_hash,
                            cfg.raw_config,
                            cfg.protocol,
                            cfg.name,
                            cfg.country,
                            cfg.host,
                            cfg.port,
                            source_id,
                            channel_id,
                            msg.message_id,
                            initial_status,
                            cfg.expires_at,
                            approved_at,
                        ),
                    )
                    extracted_total += 1

            self.db.execute(
                """
                INSERT INTO telegram_messages (channel_id, message_id, message_date, edit_date, text_hash, raw_excerpt, extracted_count)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(channel_id, message_id) DO UPDATE SET
                    edit_date = excluded.edit_date,
                    text_hash = excluded.text_hash,
                    raw_excerpt = excluded.raw_excerpt,
                    extracted_count = excluded.extracted_count,
                    processed_at = datetime('now')
                """,
                (
                    channel_id,
                    msg.message_id,
                    msg.message_date,
                    msg.edit_date,
                    text_hash,
                    (msg.text or "")[:240],
                    valid_count,
                ),
            )

        return extracted_total

    async def sync_channel(self, channel_row: sqlite3.Row, batch_size: int) -> None:
        channel_id = int(channel_row["id"])
        username = channel_row["username"]
        source_id = self._ensure_source(username)

        state = self.db.execute(
            "SELECT * FROM channel_sync_state WHERE channel_id = ?", (channel_id,)
        ).fetchone()
        if not state:
            self.db.execute("INSERT INTO channel_sync_state (channel_id) VALUES (?)", (channel_id,))
            state = self.db.execute(
                "SELECT * FROM channel_sync_state WHERE channel_id = ?", (channel_id,)
            ).fetchone()

        last_msg_id = int(state["last_message_id"])
        oldest_msg_id = int(state["oldest_message_id"])
        history_completed = bool(state["history_completed"])

        # 1. Fetch new & edited posts above/recent window
        recent_res = await self.fetcher.fetch_new_and_edited(username, last_msg_id, batch_size)
        if recent_res.wait_seconds > 0:
            self.log("WARN", username, f"Rate limited by Telegram, waiting {recent_res.wait_seconds}s")
            await asyncio.sleep(recent_res.wait_seconds)
            return
        if recent_res.error:
            self.db.execute(
                "UPDATE channel_sync_state SET last_status = 'inaccessible', last_error = ?, last_run_at = datetime('now') WHERE channel_id = ?",
                (recent_res.error[:240], channel_id),
            )
            self.log("ERROR", username, recent_res.error)
            return

        new_extracted = self._process_messages(channel_id, username, source_id, recent_res.messages)
        scanned_delta = len(recent_res.messages)
        new_last_id = max([last_msg_id] + [m.message_id for m in recent_res.messages])
        new_oldest_id = oldest_msg_id
        if recent_res.messages:
            min_recent = min(m.message_id for m in recent_res.messages)
            new_oldest_id = min_recent if oldest_msg_id == 0 else min(oldest_msg_id, min_recent)

        # 2. Paginated history backfill from newest towards oldest accessible messages
        if not history_completed and new_oldest_id > 1:
            hist_res = await self.fetcher.fetch_history_page(username, new_oldest_id, batch_size)
            if hist_res.error:
                self.log("WARN", username, f"History backfill paused: {hist_res.error}")
            elif not hist_res.messages:
                history_completed = True
            else:
                new_extracted += self._process_messages(channel_id, username, source_id, hist_res.messages)
                scanned_delta += len(hist_res.messages)
                new_oldest_id = min(m.message_id for m in hist_res.messages)
                if len(hist_res.messages) < batch_size or new_oldest_id <= 1:
                    history_completed = True

        self.db.execute(
            """
            UPDATE telegram_channels
            SET title = COALESCE(NULLIF(?, ''), title),
                channel_tg_id = COALESCE(?, channel_tg_id),
                messages_scanned = messages_scanned + ?,
                extracted_count = extracted_count + ?,
                last_synced_at = datetime('now'),
                updated_at = datetime('now')
            WHERE id = ?
            """,
            (recent_res.title, recent_res.channel_tg_id, scanned_delta, new_extracted, channel_id),
        )
        self.db.execute(
            """
            UPDATE channel_sync_state
            SET last_message_id = ?, oldest_message_id = ?, history_completed = ?,
                last_status = 'ok', last_error = '', last_run_at = datetime('now')
            WHERE channel_id = ?
            """,
            (new_last_id, new_oldest_id, 1 if history_completed else 0, channel_id),
        )
        self.db.commit()

    async def run_once(self) -> None:
        if self.get_setting("worker_enabled", "true").lower() != "true":
            return

        batch_size = max(5, min(200, int(self.get_setting("messages_per_batch", "40"))))
        channels = self.db.execute(
            "SELECT * FROM telegram_channels WHERE is_enabled = 1 ORDER BY priority DESC, id ASC"
        ).fetchall()

        for ch in channels:
            await self.sync_channel(ch, batch_size)
            await asyncio.sleep(0.5)  # Polite pacing between channels

        self.db.execute(
            "UPDATE worker_jobs SET status = 'completed', finished_at = datetime('now') WHERE status = 'queued'"
        )
        self.db.commit()


class TelethonChannelFetcher:
    def __init__(self, client):
        self.client = client

    async def fetch_new_and_edited(self, username: str, min_id: int, limit: int) -> ChannelFetchResult:
        from telethon.errors import ChannelPrivateError, FloodWaitError, UsernameInvalidError, UsernameNotOccupiedError

        try:
            entity = await self.client.get_entity(username)
            msgs = []
            # Fetch newest messages and recent window so edited posts are also checked
            async for m in self.client.iter_messages(entity, limit=limit):
                if m.message:
                    msgs.append(
                        ChannelMessage(
                            message_id=m.id,
                            text=m.message,
                            message_date=m.date.isoformat() if m.date else None,
                            edit_date=m.edit_date.isoformat() if m.edit_date else None,
                        )
                    )
            return ChannelFetchResult(
                title=getattr(entity, "title", "") or username,
                channel_tg_id=getattr(entity, "id", None),
                messages=msgs,
            )
        except FloodWaitError as fw:
            return ChannelFetchResult(username, None, [], wait_seconds=int(fw.seconds) + 1)
        except (ChannelPrivateError, UsernameInvalidError, UsernameNotOccupiedError) as exc:
            return ChannelFetchResult(username, None, [], error=f"Channel unavailable: {type(exc).__name__}")
        except Exception as exc:
            return ChannelFetchResult(username, None, [], error=f"Fetch error: {type(exc).__name__}")

    async def fetch_history_page(self, username: str, max_id: int, limit: int) -> ChannelFetchResult:
        from telethon.errors import FloodWaitError

        try:
            entity = await self.client.get_entity(username)
            msgs = []
            async for m in self.client.iter_messages(entity, limit=limit, max_id=max_id):
                if m.message:
                    msgs.append(
                        ChannelMessage(
                            message_id=m.id,
                            text=m.message,
                            message_date=m.date.isoformat() if m.date else None,
                            edit_date=m.edit_date.isoformat() if m.edit_date else None,
                        )
                    )
            return ChannelFetchResult(
                title=getattr(entity, "title", "") or username,
                channel_tg_id=getattr(entity, "id", None),
                messages=msgs,
            )
        except FloodWaitError as fw:
            return ChannelFetchResult(username, None, [], wait_seconds=int(fw.seconds) + 1)
        except Exception as exc:
            return ChannelFetchResult(username, None, [], error=f"History error: {type(exc).__name__}")


async def main() -> None:
    from dotenv import load_dotenv
    from telethon import TelegramClient
    from telethon.sessions import StringSession

    load_dotenv()
    api_id = int(os.environ["TG_API_ID"])
    api_hash = os.environ["TG_API_HASH"]
    session_str = os.environ["TG_SESSION_STRING"]
    db_path = os.environ.get("DATABASE_PATH", "../backend/data/azadiclinet.sqlite")

    db = sqlite3.connect(db_path)
    async with TelegramClient(StringSession(session_str), api_id, api_hash) as client:
        engine = SyncEngine(db, TelethonChannelFetcher(client))
        engine.log("INFO", "", "Telegram MTProto worker started")
        while True:
            await engine.run_once()
            interval = max(15, int(engine.get_setting("poll_interval_seconds", "120")))
            await asyncio.sleep(interval)


if __name__ == "__main__":
    asyncio.run(main())
