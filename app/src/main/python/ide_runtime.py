"""PyPocket IDE runtime engine for Chaquopy (CPython 3.12 on Android).

Handles:
- Script execution with streaming stdout/stderr callbacks
- Interactive input() synchronized with the Android console UI
- Thread-safe KeyboardInterrupt injection for Stop button
- Persistent InteractiveConsole REPL
- Runtime member introspection for editor autocomplete
"""

from __future__ import annotations

import builtins
import code
import ctypes
import importlib
import json
import os
import platform
import queue
import sys
import threading
import time
import traceback
from typing import Any, Callable, Optional

_execution_lock = threading.Lock()
_active_thread_id: Optional[int] = None
_stdin_queue: "queue.Queue[Optional[str]]" = queue.Queue()
_interrupt_requested = False

# Sentinel for stop/EOF
_STOP_SENTINEL = None


def setup_environment(site_packages_dir: str, home_dir: str) -> None:
    """Configure persistent user site-packages and HOME directory."""
    os.makedirs(site_packages_dir, exist_ok=True)
    os.makedirs(home_dir, exist_ok=True)
    os.environ["HOME"] = home_dir
    os.environ["PYPOCKET_SITE_PACKAGES"] = site_packages_dir
    os.environ["PYTHONUNBUFFERED"] = "1"
    if site_packages_dir not in sys.path:
        sys.path.insert(0, site_packages_dir)


class _CallbackStream:
    """File-like stream forwarding stdout/stderr chunks to Kotlin."""

    def __init__(self, callback: Callable[[str, bool], Any], is_error: bool = False):
        self._callback = callback
        self._is_error = is_error
        self.encoding = "utf-8"
        self.errors = "replace"
        self.closed = False

    def write(self, data: Any) -> int:
        if self.closed or data is None:
            return 0
        text = data if isinstance(data, str) else str(data)
        if text:
            try:
                self._callback(text, self._is_error)
            except Exception:
                pass
        return len(text)

    def writelines(self, lines: Any) -> None:
        for line in lines:
            self.write(line)

    def flush(self) -> None:
        pass

    def isatty(self) -> bool:
        return True

    def readable(self) -> bool:
        return False

    def writable(self) -> bool:
        return True

    def seekable(self) -> bool:
        return False

    def fileno(self) -> int:
        raise OSError("PyPocket virtual stream does not have a file descriptor")


class _CallbackStdin:
    """File-like stdin backed by a blocking queue fed from Android UI."""

    def __init__(self, input_callback: Callable[[str], Any]):
        self._input_callback = input_callback
        self.encoding = "utf-8"
        self.errors = "replace"
        self.closed = False

    def readline(self, size: int = -1) -> str:
        if _interrupt_requested:
            raise KeyboardInterrupt("Execution stopped by user")
        try:
            self._input_callback("")
        except Exception:
            pass
        item = _stdin_queue.get()
        if item is _STOP_SENTINEL:
            if _interrupt_requested:
                raise KeyboardInterrupt("Execution stopped by user")
            return ""
        if not item.endswith("\n"):
            item += "\n"
        return item

    def read(self, size: int = -1) -> str:
        return self.readline(size)

    def readable(self) -> bool:
        return True

    def writable(self) -> bool:
        return False

    def seekable(self) -> bool:
        return False

    def isatty(self) -> bool:
        return True


def provide_stdin(line: str) -> None:
    """Push a line of user input into the waiting script."""
    _stdin_queue.put(line)


def _clear_stdin_queue() -> None:
    while True:
        try:
            _stdin_queue.get_nowait()
        except queue.Empty:
            break


def interrupt_execution() -> bool:
    """Interrupt the currently running Python script thread via KeyboardInterrupt."""
    global _interrupt_requested
    _interrupt_requested = True
    _stdin_queue.put(_STOP_SENTINEL)

    tid = _active_thread_id
    if tid is None:
        return False

    res = ctypes.pythonapi.PyThreadState_SetAsyncExc(
        ctypes.c_ulong(tid),
        ctypes.py_object(KeyboardInterrupt),
    )
    if res > 1:
        # Revert if more than one thread was somehow affected
        ctypes.pythonapi.PyThreadState_SetAsyncExc(ctypes.c_ulong(tid), None)
        return False
    return res == 1


def _evict_project_modules(project_dir: str) -> None:
    """Remove previously imported modules located inside project_dir so edits reload cleanly."""
    norm_root = os.path.normpath(os.path.abspath(project_dir))
    to_remove = []
    for name, module in list(sys.modules.items()):
        mod_file = getattr(module, "__file__", None)
        if not mod_file:
            continue
        try:
            norm_file = os.path.normpath(os.path.abspath(mod_file))
            if norm_file.startswith(norm_root + os.sep) or norm_file == norm_root:
                to_remove.append(name)
        except Exception:
            continue
    for name in to_remove:
        sys.modules.pop(name, None)
    importlib.invalidate_caches()


def _make_interactive_input(
    stdout_stream: _CallbackStream,
    input_callback: Callable[[str], Any],
) -> Callable[..., str]:
    def _input(prompt: Any = "") -> str:
        prompt_text = "" if prompt is None else str(prompt)
        if prompt_text:
            stdout_stream.write(prompt_text)
        if _interrupt_requested:
            raise KeyboardInterrupt("Execution stopped by user")
        try:
            input_callback(prompt_text)
        except Exception:
            pass
        item = _stdin_queue.get()
        if item is _STOP_SENTINEL:
            if _interrupt_requested:
                raise KeyboardInterrupt("Execution stopped by user")
            raise EOFError("EOF when reading a line")
        line = item.rstrip("\r\n")
        stdout_stream.write(line + "\n")
        return line

    return _input


def run_script(
    script_path: str,
    code_text: str,
    project_dir: str,
    site_packages_dir: str,
    output_callback: Any,
    input_callback: Any,
) -> str:
    """Execute Python source code in the project context and stream output."""
    global _active_thread_id, _interrupt_requested

    def emit(text: str, is_error: bool) -> None:
        output_callback.onOutput(text, is_error)

    def request_input(prompt: str) -> None:
        input_callback.onInputRequested(prompt)

    if not _execution_lock.acquire(blocking=False):
        return json.dumps({
            "ok": False,
            "elapsedMs": 0,
            "error": "Інший скрипт уже виконується. Зупиніть його перед новим запуском."
        })

    _interrupt_requested = False
    _clear_stdin_queue()
    _active_thread_id = threading.get_ident()

    old_stdout = sys.stdout
    old_stderr = sys.stderr
    old_stdin = sys.stdin
    old_input = builtins.input
    old_cwd = os.getcwd()
    old_sys_path = list(sys.path)

    stdout_stream = _CallbackStream(emit, is_error=False)
    stderr_stream = _CallbackStream(emit, is_error=True)
    stdin_stream = _CallbackStdin(request_input)

    start_time = time.monotonic()
    ok = True
    error_summary = None

    try:
        setup_environment(site_packages_dir, project_dir)
        norm_project = os.path.normpath(os.path.abspath(project_dir))
        os.makedirs(norm_project, exist_ok=True)

        script_dir = os.path.dirname(os.path.abspath(script_path)) if script_path else norm_project
        _evict_project_modules(norm_project)

        sys.path = [p for p in sys.path if p not in (norm_project, script_dir)]
        if script_dir != norm_project:
            sys.path.insert(0, script_dir)
        sys.path.insert(0, norm_project)
        if site_packages_dir not in sys.path:
            sys.path.insert(0, site_packages_dir)

        os.chdir(norm_project)
        sys.stdout = stdout_stream
        sys.stderr = stderr_stream
        sys.stdin = stdin_stream
        builtins.input = _make_interactive_input(stdout_stream, request_input)

        display_path = script_path or os.path.join(norm_project, "main.py")
        sys.argv = [display_path]

        compiled = compile(code_text, display_path, "exec")
        namespace: dict[str, Any] = {
            "__name__": "__main__",
            "__file__": display_path,
            "__doc__": None,
            "__package__": None,
            "__builtins__": builtins,
        }
        exec(compiled, namespace)
    except KeyboardInterrupt:
        ok = False
        error_summary = "KeyboardInterrupt: Виконання перервано користувачем."
        stderr_stream.write(f"\n{error_summary}\n")
    except SystemExit as exc:
        code_val = exc.code
        if code_val not in (None, 0):
            ok = False
            error_summary = f"SystemExit: {code_val}"
            stderr_stream.write(f"\n{error_summary}\n")
    except SyntaxError:
        ok = False
        tb = traceback.format_exc()
        error_summary = tb.strip().splitlines()[-1] if tb.strip() else "SyntaxError"
        stderr_stream.write(tb)
    except BaseException:
        ok = False
        tb = traceback.format_exc()
        error_summary = tb.strip().splitlines()[-1] if tb.strip() else "RuntimeError"
        stderr_stream.write(tb)
    finally:
        _active_thread_id = None
        _interrupt_requested = False
        _clear_stdin_queue()
        sys.stdout = old_stdout
        sys.stderr = old_stderr
        sys.stdin = old_stdin
        builtins.input = old_input
        sys.path = old_sys_path
        try:
            os.chdir(old_cwd)
        except Exception:
            pass
        _execution_lock.release()

    elapsed_ms = int((time.monotonic() - start_time) * 1000)
    return json.dumps({
        "ok": ok,
        "elapsedMs": elapsed_ms,
        "error": error_summary,
    })


class _ReplSession:
    """Persistent interactive Python console session."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._globals: dict[str, Any] = {"__name__": "__main__", "__doc__": None}
        self._console = code.InteractiveConsole(self._globals)

    def reset(self) -> None:
        with self._lock:
            self._globals = {"__name__": "__main__", "__doc__": None}
            self._console = code.InteractiveConsole(self._globals)

    def push_line(
        self,
        line: str,
        project_dir: str,
        site_packages_dir: str,
        output_callback: Any,
    ) -> str:
        def emit(text: str, is_error: bool) -> None:
            output_callback.onOutput(text, is_error)

        stdout_stream = _CallbackStream(emit, is_error=False)
        stderr_stream = _CallbackStream(emit, is_error=True)

        start = time.monotonic()
        need_more = False

        with self._lock:
            old_stdout = sys.stdout
            old_stderr = sys.stderr
            old_cwd = os.getcwd()
            try:
                setup_environment(site_packages_dir, project_dir)
                if project_dir not in sys.path:
                    sys.path.insert(0, project_dir)
                if os.path.isdir(project_dir):
                    os.chdir(project_dir)
                sys.stdout = stdout_stream
                sys.stderr = stderr_stream
                need_more = bool(self._console.push(line))
            except KeyboardInterrupt:
                stderr_stream.write("\nKeyboardInterrupt\n")
                self._console.resetbuffer()
                need_more = False
            except BaseException:
                stderr_stream.write(traceback.format_exc())
                self._console.resetbuffer()
                need_more = False
            finally:
                sys.stdout = old_stdout
                sys.stderr = old_stderr
                try:
                    os.chdir(old_cwd)
                except Exception:
                    pass

        elapsed_ms = int((time.monotonic() - start) * 1000)
        return json.dumps({
            "more": need_more,
            "elapsedMs": elapsed_ms,
        })

    def get_names(self) -> list[str]:
        return sorted(self._globals.keys())


_repl_session = _ReplSession()


def repl_push(
    line: str,
    project_dir: str,
    site_packages_dir: str,
    output_callback: Any,
) -> str:
    return _repl_session.push_line(line, project_dir, site_packages_dir, output_callback)


def repl_reset() -> None:
    _repl_session.reset()


def get_member_completions(expr: str, partial: str = "") -> str:
    """Resolve dot-access completions (e.g. math.sq -> ['sqrt'])."""
    results: list[str] = []
    target_obj: Any = None

    clean_expr = expr.strip()
    if clean_expr:
        if clean_expr in _repl_session._globals:
            target_obj = _repl_session._globals[clean_expr]
        elif hasattr(builtins, clean_expr):
            target_obj = getattr(builtins, clean_expr)
        else:
            try:
                target_obj = importlib.import_module(clean_expr)
            except Exception:
                # Check dotted module path such as os.path
                parts = clean_expr.split(".")
                try:
                    obj = importlib.import_module(parts[0])
                    for p in parts[1:]:
                        obj = getattr(obj, p)
                    target_obj = obj
                except Exception:
                    target_obj = None

    if target_obj is not None:
        try:
            attrs = dir(target_obj)
            show_dunder = partial.startswith("_")
            for name in attrs:
                if not show_dunder and name.startswith("_"):
                    continue
                if partial and not name.startswith(partial):
                    continue
                results.append(name)
        except Exception:
            pass

    return json.dumps(sorted(set(results))[:40])


def get_runtime_info(site_packages_dir: str) -> str:
    """Return interpreter version and environment details as JSON."""
    return json.dumps({
        "pythonVersion": platform.python_version(),
        "implementation": platform.python_implementation(),
        "platform": sys.platform,
        "machine": platform.machine(),
        "sitePackages": site_packages_dir,
        "executable": sys.executable or "embedded-chaquopy",
    })
