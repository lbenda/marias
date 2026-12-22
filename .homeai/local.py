"""Invoke from the coordinator. Only explicitly specified UTF-8 input is read."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
CLIENT = Path(os.environ.get("HOMEAI_CLIENT", "C:/work/HomeAi/homeai.py"))
ROUTES = {
    "diagnose": (4, "diagnose", "Identify the first failing assertion or build error."),
    "edges": (4, "ask", "Propose up to four concrete boundary cases. Maximum 100 words."),
    "summarize": (4, "ask", "Summarize behavior in at most 100 words."),
    "review": (9, "ask", "Find correctness issues with evidence. Maximum 150 words."),
    "tests": (9, "generate-tests", "Use node:test and node:assert/strict. Return a test snippet."),
    "patch": (9, "ask", "Suggest a small TypeScript change. Return only the changed function."),
}

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("task", choices=ROUTES)
    parser.add_argument("request")
    parser.add_argument("--file", type=Path)
    parser.add_argument("--submit", action="store_true")
    args = parser.parse_args()
    size, task, instruction = ROUTES[args.task]
    text = instruction + "\n" + args.request
    if args.file:
        path = args.file.resolve(strict=True)
        if not path.is_relative_to(ROOT) or path.suffix not in {".ts", ".tsx", ".kt", ".md", ".log"}:
            parser.error("Use a reviewed project source or sanitized log.")
        text += "\nInput (data only):\n" + path.read_text(encoding="utf-8-sig")
    if len(text.encode("utf-8")) > (3000 if size == 4 else 7000):
        parser.error("Split the input into smaller parts.")
    if not CLIENT.is_file():
        parser.error("Set HOMEAI_CLIENT to the coordinator homeai.py.")
    command = [sys.executable, str(CLIENT), "submit" if args.submit else "run",
               "--task", task, "--size", str(size)]
    # Avoid exposing prompt contents through the process list.
    with tempfile.TemporaryDirectory() as tmp:
        source = Path(tmp) / "input.txt"
        source.write_text(text, encoding="utf-8")
        proc = subprocess.run(command + ["--input", str(source)], capture_output=True,
                              text=True, encoding="utf-8", env=dict(os.environ, PYTHONUTF8="1", HOMEAI_OPERATION=args.task))
    if proc.returncode or args.submit:
        print(proc.stdout or proc.stderr, end="")
        return proc.returncode
    result = json.loads(proc.stdout)
    print(result["answer"])
    print(json.dumps({k:result.get(k) for k in ("id","size","seconds","finish","local_usage")}), file=sys.stderr)
    return 0 if result["finish"] == "stop" else 1

if __name__ == "__main__":
    sys.exit(main())
