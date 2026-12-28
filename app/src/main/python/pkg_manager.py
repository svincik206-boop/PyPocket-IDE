"""Pure-Python runtime PyPI package manager for PyPocket IDE.

Supports installing/uninstalling pure-Python wheels (.whl) from PyPI directly
into a persistent user site-packages directory on Android without needing a C
compiler or subprocess pip binary.
"""

from __future__ import annotations

import importlib
import importlib.metadata
import io
import json
import os
import re
import shutil
import sys
import urllib.error
import urllib.request
import zipfile
from typing import Any, Callable, Optional

META_FILENAME = ".pypocket_packages.json"
USER_AGENT = "PyPocketIDE/1.0 (Android; Chaquopy Python 3.12)"

POPULAR_PACKAGES = [
    ("requests", "HTTP-бібліотека для зручних запитів до API"),
    ("tabulate", "Красиве форматування таблиць у консолі"),
    ("colorama", "Кросплатформні ANSI-кольори для терміналу"),
    ("pyyaml", "Парсер та генератор YAML-файлів"),
    ("jinja2", "Потужний шаблонізатор для тексту та HTML"),
    ("beautifulsoup4", "Парсинг HTML та XML документів"),
    ("click", "Створення CLI-утиліт та команд"),
    ("rich", "Форматований текст, таблиці та прогрес-бари"),
    ("flask", "Мікрофреймворк для веб-додатків та API"),
    ("python-dateutil", "Розширена робота з датами та часом"),
    ("markdown", "Конвертер Markdown у HTML"),
    ("toml", "Робота з конфігураційними файлами TOML"),
    ("pygments", "Підсвітка синтаксису для 500+ мов"),
    ("httpx", "Сучасний HTTP-клієнт з підтримкою HTTP/2"),
    ("humanize", "Людиночитабельне форматування чисел і дат"),
    ("sympy", "Символьна математика та рівняння (чистий Python)"),
    ("networkx", "Теорія графів та мережевий аналіз"),
    ("qrcode", "Генерація QR-кодів"),
    ("faker", "Генерація тестових даних (імена, email, адреси)"),
    ("validators", "Валідація URL, email, IP-адрес та ін."),
    ("six", "Утиліти сумісності Python"),
    ("more-itertools", "Додаткові функції для ітераторів"),
]


def _normalize_name(name: str) -> str:
    return re.sub(r"[-_.]+", "-", name).lower().strip()


def _parse_requirement(spec: str) -> tuple[str, Optional[str]]:
    """Extract package name and optional exact version pin."""
    cleaned = spec.strip().split(";")[0].strip()
    # Strip extras like requests[socks]
    cleaned = re.sub(r"\[.*?\]", "", cleaned)
    exact_match = re.match(r"^([A-Za-z0-9._-]+)\s*==\s*([A-Za-z0-9._+-]+)", cleaned)
    if exact_match:
        return exact_match.group(1), exact_match.group(2)
    name_match = re.match(r"^([A-Za-z0-9._-]+)", cleaned)
    if not name_match:
        raise ValueError(f"Невірний формат назви пакета: {spec}")
    return name_match.group(1), None


def _meta_path(site_packages_dir: str) -> str:
    return os.path.join(site_packages_dir, META_FILENAME)


def _load_meta(site_packages_dir: str) -> dict[str, Any]:
    path = _meta_path(site_packages_dir)
    if not os.path.exists(path):
        return {}
    try:
        with open(path, "r", encoding="utf-8") as fh:
            data = json.load(fh)
            return data if isinstance(data, dict) else {}
    except Exception:
        return {}


def _save_meta(site_packages_dir: str, meta: dict[str, Any]) -> None:
    os.makedirs(site_packages_dir, exist_ok=True)
    with open(_meta_path(site_packages_dir), "w", encoding="utf-8") as fh:
        json.dump(meta, fh, indent=2, ensure_ascii=False)


def _fetch_json(url: str, timeout: int = 20) -> dict[str, Any]:
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": "application/json"})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return json.loads(resp.read().decode("utf-8"))


def _download_bytes(url: str, timeout: int = 45) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.read()


def _select_pure_wheel(urls: list[dict[str, Any]]) -> Optional[dict[str, Any]]:
    """Prefer py3-none-any.whl, then py2.py3-none-any.whl, then any *-none-any.whl."""
    candidates = [
        u for u in urls
        if u.get("packagetype") == "bdist_wheel"
        and str(u.get("filename", "")).endswith("-none-any.whl")
        and not u.get("yanked", False)
    ]
    if not candidates:
        return None

    def score(u: dict[str, Any]) -> int:
        fn = str(u.get("filename", ""))
        if fn.endswith("-py3-none-any.whl"):
            return 3
        if fn.endswith("-py2.py3-none-any.whl"):
            return 2
        if "py3" in fn:
            return 1
        return 0

    candidates.sort(key=score, reverse=True)
    return candidates[0]


def _should_skip_dep(raw_dep: str) -> bool:
    """Filter out extras and obviously non-Android environment markers."""
    if ";" not in raw_dep:
        return False
    marker = raw_dep.split(";", 1)[1].lower()
    if "extra ==" in marker or "extra==" in marker:
        return True
    if "sys_platform == \"win32\"" in marker or "sys_platform == 'win32'" in marker:
        return True
    if "sys_platform == \"darwin\"" in marker or "sys_platform == 'darwin'" in marker:
        return True
    if "os_name == \"nt\"" in marker or "os_name == 'nt'" in marker:
        return True
    if "python_version < \"3." in marker or "python_version < '3." in marker:
        m = re.search(r"python_version\s*<\s*['\"]3\.(\d+)", marker)
        if m and int(m.group(1)) <= sys.version_info.minor:
            return True
    if "python_version <= \"3." in marker or "python_version <= '3." in marker:
        m = re.search(r"python_version\s*<=\s*['\"]3\.(\d+)", marker)
        if m and int(m.group(1)) < sys.version_info.minor:
            return True
    return False


def _safe_extract_wheel(wheel_bytes: bytes, target_dir: str) -> list[str]:
    """Extract wheel archive safely into target_dir preventing Zip Slip attacks."""
    os.makedirs(target_dir, exist_ok=True)
    root = os.path.realpath(target_dir)
    extracted: list[str] = []

    with zipfile.ZipFile(io.BytesIO(wheel_bytes), "r") as zf:
        for info in zf.infolist():
            name = info.filename
            if name.endswith("/") or name.startswith("/"):
                continue
            # Skip data/scripts outside site-packages
            if ".data/" in name and not (".data/purelib/" in name or ".data/platlib/" in name):
                continue
            rel_name = name
            if ".data/purelib/" in name:
                rel_name = name.split(".data/purelib/", 1)[1]
            elif ".data/platlib/" in name:
                rel_name = name.split(".data/platlib/", 1)[1]

            dest = os.path.realpath(os.path.join(root, rel_name))
            if not dest.startswith(root + os.sep) and dest != root:
                raise RuntimeError(f"Unsafe path in wheel archive: {name}")

            os.makedirs(os.path.dirname(dest), exist_ok=True)
            with zf.open(info, "r") as src, open(dest, "wb") as dst:
                shutil.copyfileobj(src, dst)
            extracted.append(os.path.relpath(dest, root))

    return extracted


def _install_recursive(
    spec: str,
    site_packages_dir: str,
    log: Callable[[str], None],
    visited: set[str],
    meta: dict[str, Any],
    force: bool = False,
) -> tuple[bool, str]:
    name, pinned_version = _parse_requirement(spec)
    norm = _normalize_name(name)
    if norm in visited:
        return True, ""
    visited.add(norm)

    if not force and norm in meta:
        existing_ver = meta[norm].get("version", "?")
        if pinned_version is None or existing_ver == pinned_version:
            log(f"• {name} ({existing_ver}) вже встановлено — пропускаємо.")
            return True, ""

    # Check if bundled by Chaquopy / stdlib metadata
    if not force:
        try:
            dist = importlib.metadata.distribution(name)
            if norm not in meta:
                log(f"• {name} ({dist.version}) уже доступний у середовищі.")
                return True, ""
        except importlib.metadata.PackageNotFoundError:
            pass

    url = (
        f"https://pypi.org/pypi/{name}/{pinned_version}/json"
        if pinned_version
        else f"https://pypi.org/pypi/{name}/json"
    )
    log(f"↓ Отримання метаданих {spec} з PyPI...")
    try:
        data = _fetch_json(url)
    except urllib.error.HTTPError as exc:
        if exc.code == 404:
            return False, f"Пакет '{spec}' не знайдено на PyPI."
        return False, f"HTTP помилка {exc.code} під час пошуку '{spec}'."
    except Exception as exc:
        return False, f"Не вдалося підключитися до PyPI: {exc}"

    info = data.get("info", {})
    real_name = info.get("name", name)
    version = info.get("version", "0.0.0")
    summary = info.get("summary", "") or ""
    urls = data.get("urls", [])

    wheel = _select_pure_wheel(urls)
    if wheel is None:
        return False, (
            f"Пакет '{real_name} {version}' не має pure-Python wheel (*-none-any.whl). "
            f"Він містить нативний C/Rust код для ПК.\n"
            f"Порада: додайте install(\"{real_name}\") у блок chaquopy.defaultConfig.pip "
            f"у файлі app/build.gradle.kts та перезберіть APK."
        )

    wheel_url = wheel.get("url")
    wheel_file = wheel.get("filename", "")
    wheel_size_kb = max(1, int(wheel.get("size", 0)) // 1024)
    log(f"↓ Завантаження {wheel_file} ({wheel_size_kb} KB)...")

    try:
        wheel_bytes = _download_bytes(wheel_url)
    except Exception as exc:
        return False, f"Помилка завантаження {wheel_file}: {exc}"

    # Remove old files if updating
    if norm in meta:
        _remove_recorded_files(site_packages_dir, meta[norm].get("files", []))

    log(f"⚙ Розпакування {real_name}=={version}...")
    try:
        extracted_files = _safe_extract_wheel(wheel_bytes, site_packages_dir)
    except Exception as exc:
        return False, f"Помилка розпакування {wheel_file}: {exc}"

    raw_deps = info.get("requires_dist") or []
    install_deps: list[str] = []
    for dep in raw_deps:
        if _should_skip_dep(dep):
            continue
        install_deps.append(dep)

    meta[norm] = {
        "name": real_name,
        "version": version,
        "summary": summary,
        "files": extracted_files,
        "dependencies": [_parse_requirement(d)[0] for d in install_deps if _safe_name(d)],
        "source": "pypi-user",
    }
    _save_meta(site_packages_dir, meta)

    for dep in install_deps:
        try:
            dep_name, _ = _parse_requirement(dep)
            dep_norm = _normalize_name(dep_name)
            if dep_norm in visited:
                continue
            ok, err = _install_recursive(dep_name, site_packages_dir, log, visited, meta, force=False)
            if not ok:
                log(f"⚠ Не вдалося встановити залежність {dep_name}: {err}")
        except Exception:
            continue

    return True, f"{real_name}=={version}"


def _safe_name(dep: str) -> bool:
    try:
        _parse_requirement(dep)
        return True
    except Exception:
        return False


def _remove_recorded_files(site_packages_dir: str, files: list[str]) -> None:
    root = os.path.realpath(site_packages_dir)
    parent_dirs: set[str] = set()
    for rel in files:
        full = os.path.realpath(os.path.join(root, rel))
        if not full.startswith(root + os.sep):
            continue
        if os.path.isfile(full) or os.path.islink(full):
            try:
                os.remove(full)
                parent_dirs.add(os.path.dirname(full))
            except Exception:
                pass
    # Clean up empty dirs bottom-up
    for d in sorted(parent_dirs, key=len, reverse=True):
        cur = d
        while cur != root and cur.startswith(root + os.sep):
            try:
                if not os.listdir(cur):
                    os.rmdir(cur)
                else:
                    break
            except Exception:
                break
            cur = os.path.dirname(cur)


def install_package(spec: str, site_packages_dir: str, log_callback: Any) -> str:
    """Public entry point called from Kotlin to install a package."""
    def log(msg: str) -> None:
        try:
            log_callback.onLog(msg)
        except Exception:
            pass

    os.makedirs(site_packages_dir, exist_ok=True)
    if site_packages_dir not in sys.path:
        sys.path.insert(0, site_packages_dir)

    meta = _load_meta(site_packages_dir)
    visited: set[str] = set()
    ok, message = _install_recursive(spec, site_packages_dir, log, visited, meta, force=True)
    importlib.invalidate_caches()
    if ok:
        log(f"✓ Успішно встановлено {message}!")
    else:
        log(f"✗ {message}")
    return json.dumps({"ok": ok, "message": message})


def uninstall_package(name: str, site_packages_dir: str) -> str:
    """Remove a user-installed package from site_packages_dir."""
    meta = _load_meta(site_packages_dir)
    norm = _normalize_name(name)
    if norm not in meta:
        return json.dumps({
            "ok": False,
            "message": f"Пакет '{name}' не знайдено серед користувацьких пакетів."
        })
    entry = meta.pop(norm)
    _remove_recorded_files(site_packages_dir, entry.get("files", []))
    _save_meta(site_packages_dir, meta)
    importlib.invalidate_caches()
    return json.dumps({
        "ok": True,
        "message": f"Видалено {entry.get('name', name)} ({entry.get('version', '')})."
    })


def list_packages(site_packages_dir: str) -> str:
    """List user-installed and bundled Python packages as JSON array."""
    os.makedirs(site_packages_dir, exist_ok=True)
    if site_packages_dir not in sys.path:
        sys.path.insert(0, site_packages_dir)

    meta = _load_meta(site_packages_dir)
    items: list[dict[str, Any]] = []
    seen_norms: set[str] = set()

    for norm, entry in sorted(meta.items()):
        seen_norms.add(norm)
        items.append({
            "name": entry.get("name", norm),
            "version": entry.get("version", ""),
            "summary": entry.get("summary", ""),
            "isUserInstalled": True,
            "isPurePython": True,
        })

    try:
        for dist in importlib.metadata.distributions():
            name = dist.metadata.get("Name") or ""
            if not name:
                continue
            norm = _normalize_name(name)
            if norm in seen_norms:
                continue
            seen_norms.add(norm)
            items.append({
                "name": name,
                "version": dist.version or "",
                "summary": dist.metadata.get("Summary") or "Вбудований пакет середовища",
                "isUserInstalled": False,
                "isPurePython": True,
            })
    except Exception:
        pass

    return json.dumps(items)


def search_pypi(query: str) -> str:
    """Search popular catalog and query PyPI directly for exact package match."""
    q = query.strip().lower()
    results: list[dict[str, Any]] = []
    seen: set[str] = set()

    for name, desc in POPULAR_PACKAGES:
        if not q or q in name.lower() or q in desc.lower():
            results.append({
                "name": name,
                "version": "",
                "summary": desc,
                "isPurePython": True,
            })
            seen.add(_normalize_name(name))

    if q and _normalize_name(q) not in seen and re.match(r"^[a-z0-9._-]+$", q):
        try:
            data = _fetch_json(f"https://pypi.org/pypi/{q}/json", timeout=10)
            info = data.get("info", {})
            wheel = _select_pure_wheel(data.get("urls", []))
            results.insert(0, {
                "name": info.get("name", q),
                "version": info.get("version", ""),
                "summary": info.get("summary", "") or "",
                "isPurePython": wheel is not None,
            })
        except Exception:
            pass

    return json.dumps(results[:30])
