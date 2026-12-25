"""Produce the next bounded Marias task for an autonomous agent run."""
import json
import subprocess
import sys
import time
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
HOMEAI = Path("C:/work/HomeAi")
TASKS = ROOT / "work" / "tasks"
PROGRESS = ROOT / ".homeai" / "PROGRESS.md"

PRIORITY = [
    "T-047-generic-action-renderer.md",
    "T-048-dynamic-control-mapping.md",
    "T-049-generic-ui-api-integration.md",
    "T-022-rules-violations.md",
    "T-023-rules-two-sevens.md",
    "T-038-rules-contract-selection.md",
    "T-039-rules-bidding-ladder-and-scoring.md",
    "T-018-rules-trump-doubling.md",
]


def run(command):
    try:
        result = subprocess.run(
            command,
            cwd=ROOT,
            capture_output=True,
            text=True,
            encoding="utf-8",
            timeout=30,
        )
        return result.returncode, result.stdout.strip(), result.stderr.strip()
    except Exception as exc:
        return 3, "", type(exc).__name__


def next_task():
    for name in PRIORITY:
        path = TASKS / name
        if not path.is_file():
            continue
        text = path.read_text(encoding="utf-8")
        if "- Status: Todo" in text:
            return name, path
    return None, None


def main():
    code, stdout, stderr = run(
        [sys.executable, str(HOMEAI / "homeai.py"), "nodes"]
    )
    nodes = json.loads(stdout) if code == 0 and stdout else {}

    quota_code, quota_stdout, quota_stderr = run(
        [sys.executable, str(HOMEAI / "quota.py")]
    )
    try:
        quota = json.loads(quota_stdout) if quota_stdout else {"decision": "unknown"}
    except json.JSONDecodeError:
        quota = {"decision": "unknown", "reason": "invalid quota output"}

    task_name, task_path = next_task()
    metrics_code, metrics_stdout, metrics_stderr = run(
        [sys.executable, str(ROOT / ".homeai" / "metrics.py")]
    )
    try:
        metrics = json.loads(metrics_stdout) if metrics_stdout else {}
    except json.JSONDecodeError:
        metrics = {}
    result = {
        "observed": time.strftime("%Y-%m-%dT%H:%M:%S"),
        "nodes": nodes,
        "quota": quota,
        "quota_code": quota_code,
        "next_task": task_name,
        "progress": str(PROGRESS),
        "routing": str(ROOT / ".homeai" / "ROUTING.md"),
        "metrics": metrics,
        "continue": (
            nodes.get("4") is True
            or nodes.get("9") is True
        )
        and task_name is not None,
        "codex_quota_is_advisory": quota.get("decision") == "pause",
    }
    status_path = ROOT / ".homeai" / "autonomous-status.json"
    status_path.write_text(
        json.dumps(result, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
