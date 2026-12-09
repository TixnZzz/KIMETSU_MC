#!/usr/bin/env python3
"""Record one Edit Log entry in Context/Edit-Log.md.

Usage:
  python tools/context/log-edit.py --quest Q-ID --files "path/a, path/b" \
      --summary "what changed and why" --validation "checks run and limits"

- Keeps the newest 10 entries (3 lines each) between the log markers.
- Older entries move to Context/archive/edit-log/YYYY-MM.md automatically.
- An existing entry with the same Quest ID is replaced and moved to the top.
- Uses an exclusive lock file plus atomic replace so several agents can run it.
  If the lock is held, it waits and retries; it never deletes another agent's lock.
"""
from __future__ import annotations

import argparse
import datetime as dt
import os
import re
import socket
import sys
import tempfile
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CONTEXT = ROOT / "Context"
LOG = CONTEXT / "Edit-Log.md"
ARCHIVE_DIR = CONTEXT / "archive" / "edit-log"
LOCK = CONTEXT / ".edit-log.lock"

KEEP = 10
START, END = "<!-- log:start -->", "<!-- log:end -->"
QUEST_RE = re.compile(r"^Q-\d{8}-[a-z0-9]+(?:-[a-z0-9]+)*$")
ENTRY_HEAD_RE = re.compile(r"^- \d{4}-\d{2}-\d{2} \d{2}:\d{2}Z · (Q-[^ ]+) · ")
MAX_FIELD = 400
LOCK_TIMEOUT = 60.0
SECRET_RE = re.compile(
    r"(?i)(password|passwd|secret|api[_-]?key|token)\s*[:=]\s*\S+"
    r"|gh[pousr]_[A-Za-z0-9]{20,}|sk-[A-Za-z0-9]{20,}|AKIA[0-9A-Z]{16}"
    r"|-----BEGIN [A-Z ]*PRIVATE KEY-----"
)


def fail(msg: str) -> None:
    print(f"log-edit: {msg}", file=sys.stderr)
    sys.exit(2)


def clean(name: str, value: str) -> str:
    value = " ".join(value.split())  # collapse newlines/tabs so an entry stays 3 lines
    if not value:
        fail(f"--{name} must not be empty")
    if len(value) > MAX_FIELD:
        fail(f"--{name} is longer than {MAX_FIELD} characters; link long evidence instead")
    if "<!--" in value or "-->" in value:
        fail(f"--{name} must not contain HTML comment markers")
    if SECRET_RE.search(value):
        fail(f"--{name} looks like it contains a secret; remove it")
    return value


def clean_files(raw: str) -> str:
    parts = [p.strip().replace("\\", "/") for p in raw.split(",")]
    parts = [p for p in parts if p]
    if not parts:
        fail("--files must list at least one path")
    for p in parts:
        if p.lower() in {"all", "*", "."}:
            fail("--files must name explicit paths, not 'all'")
        if p.startswith("/") or re.match(r"^[A-Za-z]:", p) or ".." in Path(p).parts:
            fail(f"--files path must be relative to the repository: {p}")
    return clean("files", ", ".join(parts))


def acquire_lock() -> int:
    deadline = time.monotonic() + LOCK_TIMEOUT
    delay = 0.1
    while True:
        try:
            fd = os.open(str(LOCK), os.O_CREAT | os.O_EXCL | os.O_WRONLY)
            os.write(fd, f"pid={os.getpid()} host={socket.gethostname()} at={time.time():.0f}\n".encode())
            return fd
        except FileExistsError:
            if time.monotonic() > deadline:
                fail(
                    f"lock {LOCK.relative_to(ROOT)} still held after {LOCK_TIMEOUT:.0f}s; "
                    "another agent may be writing. Retry later; do not delete the lock unless the user confirms it is stale."
                )
            time.sleep(delay)
            delay = min(delay * 2, 2.0)


def release_lock(fd: int) -> None:
    os.close(fd)
    try:
        os.remove(LOCK)
    except FileNotFoundError:
        pass


def atomic_write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp = tempfile.mkstemp(prefix=f".{path.name}.", suffix=".tmp", dir=str(path.parent))
    try:
        with os.fdopen(fd, "w", encoding="utf-8", newline="\n") as f:
            f.write(text)
            f.flush()
            os.fsync(f.fileno())
        for attempt in range(10):  # Windows may briefly refuse replace while a reader has the file open
            try:
                os.replace(tmp, path)
                return
            except PermissionError:
                if attempt == 9:
                    raise
                time.sleep(0.2)
    finally:
        if os.path.exists(tmp):
            os.remove(tmp)


def parse_entries(body: str) -> list[list[str]]:
    entries: list[list[str]] = []
    for line in body.splitlines():
        if not line.strip():
            continue
        if ENTRY_HEAD_RE.match(line):
            entries.append([line])
        elif entries:
            entries[-1].append(line)
        else:
            fail("Edit-Log.md has unexpected text between markers; fix it by hand first")
    return entries


def entry_quest(entry: list[str]) -> str:
    return ENTRY_HEAD_RE.match(entry[0]).group(1)


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--quest", required=True)
    ap.add_argument("--files", required=True)
    ap.add_argument("--summary", required=True)
    ap.add_argument("--validation", required=True)
    a = ap.parse_args()

    quest = a.quest.strip()
    if not QUEST_RE.match(quest):
        fail("--quest must look like Q-YYYYMMDD-short-name (lowercase a-z, 0-9, '-')")
    files = clean_files(a.files)
    summary = clean("summary", a.summary)
    validation = clean("validation", a.validation)

    now = dt.datetime.now(dt.timezone.utc)
    new_entry = [
        f"- {now:%Y-%m-%d %H:%M}Z · {quest} · {files}",
        f"  - แก้: {summary}",
        f"  - ตรวจ: {validation}",
    ]

    fd = acquire_lock()
    try:
        if not LOG.exists():
            fail(f"{LOG.relative_to(ROOT)} not found")
        text = LOG.read_text(encoding="utf-8")
        if text.count(START) != 1 or text.count(END) != 1 or text.index(START) > text.index(END):
            fail("Edit-Log.md log markers are missing or broken")
        pre, rest = text.split(START, 1)
        body, post = rest.split(END, 1)

        entries = [e for e in parse_entries(body) if entry_quest(e) != quest]
        entries.insert(0, new_entry)
        keep, old = entries[:KEEP], entries[KEEP:]

        if old:
            archive = ARCHIVE_DIR / f"{now:%Y-%m}.md"
            if archive.resolve().parent != ARCHIVE_DIR.resolve():
                fail("archive path resolved outside Context/archive/edit-log")
            existing = archive.read_text(encoding="utf-8") if archive.exists() else f"# Edit Log archive {now:%Y-%m}\n\n"
            if not existing.endswith("\n"):
                existing += "\n"
            atomic_write(archive, existing + "".join("\n".join(e) + "\n" for e in old))

        new_body = "\n" + "".join("\n".join(e) + "\n" for e in keep)
        atomic_write(LOG, pre + START + new_body + END + post)
    finally:
        release_lock(fd)

    print(f"log-edit: recorded {quest} ({len(keep)} kept, {len(old)} archived)")


if __name__ == "__main__":
    main()
