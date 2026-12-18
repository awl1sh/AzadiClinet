import asyncio
import sqlite3
import tempfile
import unittest
from pathlib import Path

from extractor import extract_configs_from_text
from telegram_worker import ChannelFetchResult, ChannelMessage, SyncEngine


class FakeChannelFetcher:
    def __init__(self, pages):
        self.pages = pages  # username -> list of ChannelMessage ordered newest to oldest

    async def fetch_new_and_edited(self, username: str, min_id: int, limit: int) -> ChannelFetchResult:
        if username == "PrivateBrokenChannel":
            return ChannelFetchResult(username, None, [], error="Channel unavailable: ChannelPrivateError")
        msgs = self.pages.get(username, [])[:limit]
        return ChannelFetchResult(title=f"Title {username}", channel_tg_id=123456, messages=msgs)

    async def fetch_history_page(self, username: str, max_id: int, limit: int) -> ChannelFetchResult:
        older = [m for m in self.pages.get(username, []) if m.message_id < max_id][:limit]
        return ChannelFetchResult(title=f"Title {username}", channel_tg_id=123456, messages=older)


class WorkerAndExtractorTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.db_path = Path(self.tmp.name) / "test.sqlite"
        self.db = sqlite3.connect(str(self.db_path))
        sql_dir = Path(__file__).resolve().parent.parent / "database" / "migrations"
        for sql_file in sorted(sql_dir.glob("*.sql")):
            self.db.executescript(sql_file.read_text(encoding="utf-8"))
        self.db.execute("INSERT INTO app_settings (key, value) VALUES ('worker_enabled', 'true')")
        self.db.execute("INSERT INTO app_settings (key, value) VALUES ('messages_per_batch', '2')")
        self.db.execute("INSERT INTO app_settings (key, value) VALUES ('auto_publish', 'true')")
        self.db.commit()

    def tearDown(self):
        self.db.close()
        self.tmp.cleanup()

    def test_extractor_parses_all_supported_protocols_and_deduplicates(self):
        sample = """
        🇩🇪 Server 1: vless://11111111-1111-1111-1111-111111111111@de1.example.com:443?type=ws#DE-One
        Duplicate with renamed tag: vless://11111111-1111-1111-1111-111111111111@de1.example.com:443?type=ws#DE-Renamed
        Trojan: trojan://pass123@nl.example.com:443#[NL]-Fast
        SOCKS: socks5://user:pass@1.2.3.4:1080#SocksProxy
        HTTP: http://u:p@5.6.7.8:8080#HttpProxy
        Sub: https://example.com/sub/configs.txt
        Invalid: vless://@badhost:99999
        """
        items = extract_configs_from_text(sample)
        valid = [i for i in items if i.is_valid]
        invalid = [i for i in items if not i.is_valid]
        protocols = {i.protocol for i in valid}
        self.assertEqual(protocols, {"vless", "trojan", "socks", "http", "subscription"})
        self.assertEqual(len([i for i in valid if i.protocol == "vless"]), 1)  # deduplicated
        self.assertEqual(len(invalid), 1)

    def test_paginated_history_new_posts_edits_and_unavailable_channel(self):
        self.db.execute(
            "INSERT INTO telegram_channels (username, invite_link, priority) VALUES ('PublicSub', 'https://t.me/PublicSub', 20)"
        )
        self.db.execute(
            "INSERT INTO telegram_channels (username, invite_link, priority) VALUES ('PrivateBrokenChannel', 'https://t.me/PrivateBrokenChannel', 5)"
        )
        self.db.commit()

        pages = {
            "PublicSub": [
                ChannelMessage(103, "vless://aaaa1111-1111-1111-1111-111111111111@de.example.com:443#NewPost", "2026-12-18", None),
                ChannelMessage(102, "trojan://pw1@us.example.com:443#SecondPost", "2026-12-17", None),
                ChannelMessage(101, "socks5://u:p@fr.example.com:1080#OldHistoryPost", "2026-12-16", None),
            ]
        }
        fetcher = FakeChannelFetcher(pages)
        engine = SyncEngine(self.db, fetcher)

        asyncio.run(engine.run_once())

        # Batch=2 fetched recent (103, 102) + 1 history page (101)
        configs = self.db.execute("SELECT protocol, status FROM configs").fetchall()
        self.assertEqual(len(configs), 3)

        # Simulate editing message 103
        pages["PublicSub"][0] = ChannelMessage(
            103,
            "vless://aaaa1111-1111-1111-1111-111111111111@de.example.com:443#EditedName",
            "2026-12-18",
            "2026-12-18T12:00:00",
        )
        asyncio.run(engine.run_once())
        updated = self.db.execute("SELECT name, change_history FROM configs WHERE message_id = 103").fetchone()
        self.assertEqual(updated[0], "EditedName")
        self.assertIn("PublicSub", updated[1])

        broken = self.db.execute(
            "SELECT css.last_status FROM channel_sync_state css JOIN telegram_channels tc ON tc.id = css.channel_id WHERE tc.username = 'PrivateBrokenChannel'"
        ).fetchone()
        self.assertEqual(broken[0], "inaccessible")


if __name__ == "__main__":
    unittest.main()
