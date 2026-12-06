"""Single aggregation deployment; isolate ordinary engine jobs from the key listener."""
import os
import signal
import subprocess
import sys
import time
from pathlib import Path


def main():
    if os.getuid() != 0:
        raise RuntimeError("Supervisor needs to drop privileges for engine jobs")
    root = Path(os.environ.get("RUNTIME_ENGINE_ROOT") or "/workspace/tmp/runtime-engine")
    root.mkdir(parents=True, exist_ok=True)
    os.chown(root, 65534, 65534)
    engine_env = {k: v for k, v in os.environ.items()
                  if not k.startswith(("PAILLIER_", "VAULT_"))}
    engine_env["RUNTIME_ENGINE_ROOT"] = str(root)
    children = []

    def stop(*_):
        raise SystemExit(0)

    signal.signal(signal.SIGTERM, stop)
    signal.signal(signal.SIGINT, stop)
    try:
        children.append(subprocess.Popen(["gunicorn", "--bind", "0.0.0.0:18110",
            "--timeout", "600", "--certfile", "/custody/tls.crt", "--keyfile",
            "/custody/tls.key", "gemifl.phe_utils.key_service:application"]))
        children.append(subprocess.Popen([sys.executable, "-m", "gemifl.runtime.node"],
            env=engine_env, user=65534, group=65534, extra_groups=[]))
        while all(c.poll() is None for c in children):
            time.sleep(0.5)
        raise SystemExit(1)
    finally:
        for child in children:
            if child.poll() is None:
                child.terminate()
        for child in children:
            try:
                child.wait(timeout=10)
            except subprocess.TimeoutExpired:
                child.kill()
                child.wait()


if __name__ == "__main__":
    main()
