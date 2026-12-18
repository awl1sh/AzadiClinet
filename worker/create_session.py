import asyncio
import os
from telethon import TelegramClient
from telethon.sessions import StringSession


async def generate_session() -> None:
    api_id = int(input("Enter TG_API_ID: ").strip())
    api_hash = input("Enter TG_API_HASH: ").strip()
    async with TelegramClient(StringSession(), api_id, api_hash) as client:
        print("\nStore this StringSession ONLY in worker/.env on your private VPS:")
        print(client.session.save())


if __name__ == "__main__":
    asyncio.run(generate_session())
