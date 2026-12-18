import base64
import hashlib
import json
import re
from dataclasses import dataclass
from datetime import datetime, timezone
from typing import List, Optional
from urllib.parse import parse_qs, unquote, urlparse

LINK_PATTERN = re.compile(
    r"(?:vless|vmess|trojan|ss|socks5?|https?)://[^\s<>\"'`\u200c]+",
    re.IGNORECASE,
)

FLAG_TO_COUNTRY = {
    "🇩🇪": "DE", "🇺🇸": "US", "🇳🇱": "NL", "🇬🇧": "GB", "🇫🇷": "FR",
    "🇫🇮": "FI", "🇹🇷": "TR", "🇸🇬": "SG", "🇯🇵": "JP", "🇨🇦": "CA",
    "🇦🇪": "AE", "🇸🇪": "SE", "🇨🇭": "CH", "🇵🇱": "PL", "🇷🇺": "RU",
    "🇺🇦": "UA", "🇮🇹": "IT", "🇪🇸": "ES", "🇦🇺": "AU", "🇰🇷": "KR",
}

COUNTRY_KEYWORDS = {
    "germany": "DE", "frankfurt": "DE", "deutschland": "DE",
    "united states": "US", "usa": "US", "new york": "US", "los angeles": "US",
    "netherlands": "NL", "amsterdam": "NL", "holland": "NL",
    "united kingdom": "GB", "london": "GB", "uk": "GB",
    "france": "FR", "paris": "FR",
    "finland": "FI", "helsinki": "FI",
    "turkey": "TR", "istanbul": "TR",
    "singapore": "SG",
    "japan": "JP", "tokyo": "JP",
    "canada": "CA", "toronto": "CA",
    "uae": "AE", "dubai": "AE",
    "sweden": "SE", "stockholm": "SE",
    "switzerland": "CH", "zurich": "CH",
    "poland": "PL",
}


@dataclass
class ExtractedConfig:
    raw_config: str
    protocol: str
    name: str
    country: str
    host: str
    port: int
    normalized_hash: str
    is_valid: bool
    validation_error: str = ""
    expires_at: Optional[str] = None


def _decode_b64(data: str) -> str:
    s = data.strip().replace("-", "+").replace("_", "/")
    while len(s) % 4 != 0:
        s += "="
    return base64.b64decode(s).decode("utf-8")


def _detect_country(text: str) -> str:
    for flag, code in FLAG_TO_COUNTRY.items():
        if flag in text:
            return code
    bracket_match = re.search(r"[\[\(]([A-Z]{2})[\]\)]", text)
    if bracket_match:
        return bracket_match.group(1)
    lower = text.lower()
    for kw, code in COUNTRY_KEYWORDS.items():
        if kw in lower:
            return code
    return "UN"


def _parse_expiry(raw_val: Optional[str]) -> Optional[str]:
    if not raw_val:
        return None
    try:
        ts = int(raw_val)
        if ts > 1_000_000_000_000:
            ts //= 1000
        if ts > 1_600_000_000:
            return datetime.fromtimestamp(ts, tz=timezone.utc).strftime("%Y-%m-%d %H:%M:%S")
    except ValueError:
        pass
    return None


def _is_subscription_url(url_str: str, full_text: str) -> bool:
    parsed = urlparse(url_str)
    if parsed.scheme.lower() != "https":
        return False
    host = (parsed.hostname or "").lower()
    if host in ("t.me", "telegram.me", "github.com") and "/raw/" not in parsed.path:
        return False
    path_lower = parsed.path.lower()
    sub_markers = (
        "/sub", "sub=", "configs.txt", ".txt", ".yaml", ".yml", "raw", "base64", "vless", "clash"
    )
    return any(m in path_lower or m in parsed.query.lower() for m in sub_markers) or (
        "subscription" in full_text.lower() or "اشتراک" in full_text
    )


def _canonical_hash(canonical_str: str) -> str:
    return hashlib.sha256(canonical_str.encode("utf-8")).hexdigest()


def parse_single_link(raw_link: str, context_text: str = "") -> Optional[ExtractedConfig]:
    link = raw_link.strip().rstrip(".,;)")
    scheme = link.split("://", 1)[0].lower()

    if scheme == "vmess":
        payload = link[8:].split("#", 1)[0]
        try:
            obj = json.loads(_decode_b64(payload))
            host = str(obj.get("add", "")).strip()
            port = int(obj.get("port", 0))
            uid = str(obj.get("id", "")).strip()
            if not host or not (1 <= port <= 65535) or not uid:
                return ExtractedConfig(link, "vmess", "", "UN", host, port, _canonical_hash(link), False, "missing vmess fields")
            name = str(obj.get("ps", "")).strip() or f"VMess {host}:{port}"
            country = _detect_country(f"{name} {context_text}")
            canonical = f"vmess://{uid}@{host.lower()}:{port}?net={obj.get('net','')}&tls={obj.get('tls','')}"
            exp = _parse_expiry(str(obj.get("exp", "")))
            return ExtractedConfig(link, "vmess", name, country, host, port, _canonical_hash(canonical), True, "", exp)
        except Exception as exc:
            return ExtractedConfig(link, "vmess", "", "UN", "", 0, _canonical_hash(link), False, f"invalid vmess json: {exc}")

    if scheme == "ss" and "@" not in link[5:]:
        frag_split = link[5:].split("#", 1)
        try:
            decoded = _decode_b64(frag_split[0])
            rebuilt = f"ss://{decoded}" + (f"#{frag_split[1]}" if len(frag_split) > 1 else "")
            parsed = urlparse(rebuilt)
        except Exception:
            return ExtractedConfig(link, "ss", "", "UN", "", 0, _canonical_hash(link), False, "invalid ss base64")
    else:
        parsed = urlparse(link)

    if scheme in ("http", "https"):
        # Distinguish HTTP proxy vs HTTPS subscription URL
        if parsed.username and parsed.password and parsed.port:
            host = parsed.hostname or ""
            port = parsed.port or 0
            if not host or not (1 <= port <= 65535):
                return ExtractedConfig(link, "http", "", "UN", host, port, _canonical_hash(link), False, "invalid http proxy")
            name = unquote(parsed.fragment) or f"HTTP {host}:{port}"
            country = _detect_country(f"{name} {context_text}")
            canonical = f"http://{parsed.username}:{parsed.password}@{host.lower()}:{port}"
            return ExtractedConfig(link, "http", name, country, host, port, _canonical_hash(canonical), True)
        if _is_subscription_url(link, context_text):
            host = parsed.hostname or ""
            name = unquote(parsed.fragment) or f"Subscription ({host})"
            canonical = f"https://{host.lower()}{parsed.path}?{parsed.query}"
            return ExtractedConfig(link, "subscription", name, _detect_country(f"{name} {context_text}"), host, 443, _canonical_hash(canonical), True)
        return None

    host = parsed.hostname or ""
    try:
        port = parsed.port or 0
    except ValueError:
        port = 0

    if not host or not (1 <= port <= 65535):
        return ExtractedConfig(link, scheme, "", "UN", host, port, _canonical_hash(link), False, "invalid host or port")

    if scheme == "vless" and not parsed.username:
        return ExtractedConfig(link, "vless", "", "UN", host, port, _canonical_hash(link), False, "missing vless uuid")
    if scheme == "trojan" and not parsed.username:
        return ExtractedConfig(link, "trojan", "", "UN", host, port, _canonical_hash(link), False, "missing trojan password")
    if scheme == "ss" and not parsed.username:
        return ExtractedConfig(link, "ss", "", "UN", host, port, _canonical_hash(link), False, "missing shadowsocks credentials")

    protocol_norm = "shadowsocks" if scheme == "ss" else ("socks" if scheme in ("socks", "socks5") else scheme)
    qs = parse_qs(parsed.query)
    exp = _parse_expiry((qs.get("exp") or qs.get("expire") or [None])[0])
    name = unquote(parsed.fragment).strip() or f"{protocol_norm.upper()} {host}:{port}"
    country = _detect_country(f"{name} {context_text}")
    canonical = f"{protocol_norm}://{parsed.username or ''}@{host.lower()}:{port}?{parsed.query}"

    return ExtractedConfig(
        raw_config=link,
        protocol=protocol_norm,
        name=name,
        country=country,
        host=host,
        port=port,
        normalized_hash=_canonical_hash(canonical),
        is_valid=True,
        expires_at=exp,
    )


def extract_configs_from_text(text: str) -> List[ExtractedConfig]:
    if not text:
        return []
    seen = set()
    results: List[ExtractedConfig] = []
    for match in LINK_PATTERN.finditer(text):
        item = parse_single_link(match.group(0), text)
        if item is None:
            continue
        if item.normalized_hash in seen:
            continue
        seen.add(item.normalized_hash)
        results.append(item)
    return results
