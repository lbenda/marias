"""Compute deterministic Marias task completion and human-blocked percentages."""
import json
import re
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
TASKS = ROOT / "work" / "tasks"
OUT_JSON = ROOT / ".homeai" / "metrics.json"
OUT_MD = ROOT / ".homeai" / "metrics.md"

STATUS_RE = re.compile(r"(?m)^- Status: (Merged|Done|Todo|In Progress|Blocked)\s*$")


def read_status(path):
    match = STATUS_RE.search(path.read_text(encoding="utf-8"))
    return match.group(1) if match else None


def human_blocked_ids():
    questions = ROOT / ".homeai" / "questions.md"
    if not questions.exists():
        return set()
    ids = set()
    for line in questions.read_text(encoding="utf-8").splitlines():
        if line.startswith("- [ ] "):
            match = re.search(r"\b(T-\d+)\b", line)
            if match:
                ids.add(match.group(1))
    return ids


def apply_answers():
    answers = ROOT / ".homeai" / "answers.md"
    questions = ROOT / ".homeai" / "questions.md"
    if not answers.exists() or not questions.exists():
        return
    answered = set()
    for line in answers.read_text(encoding="utf-8").splitlines():
        match = re.match(r"^Q-(\d+):\s*(.+?)\s*$", line)
        if match and match.group(2) not in ("sem napiš odpověď", "..."):
            answered.add(match.group(1))
    text = questions.read_text(encoding="utf-8")
    for question_id in {item[0] for item in answered}:
        text = re.sub(
            rf"^- \[ \] (\*\*Q-{re.escape(question_id)}\b)",
            r"- [x] \1",
            text,
            count=1,
            flags=re.MULTILINE,
        )
    questions.write_text(text, encoding="utf-8")


def main():
    apply_answers()
    counts = {
        "Merged": 0,
        "Done": 0,
        "Todo": 0,
        "In Progress": 0,
        "Blocked": 0,
    }
    blocked_tasks = []
    for path in sorted(TASKS.glob("*.md")):
        status = read_status(path)
        if status:
            counts[status] += 1
        if status == "Blocked":
            match = re.match(r"(T-\d+)", path.stem)
            if match:
                blocked_tasks.append(match.group(1))

    total = sum(counts.values())
    completed = counts["Merged"] + counts["Done"]
    human_ids = human_blocked_ids().intersection(blocked_tasks)
    human_blocked = len(human_ids)

    result = {
        "total_tasks": total,
        "completed_tasks": completed,
        "completed_pct": round(100 * completed / total, 1) if total else 0.0,
        "human_blocked_tasks": human_blocked,
        "human_blocked_pct": round(100 * human_blocked / total, 1) if total else 0.0,
        "blocked_tasks": len(blocked_tasks),
        "counts": counts,
    }
    OUT_JSON.write_text(
        json.dumps(result, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    OUT_MD.write_text(
        "# Stav Mariáše\n\n"
        f"- Dokončeno: **{result['completed_pct']} %** "
        f"({completed}/{total})\n"
        f"- Blokováno člověkem: **{result['human_blocked_pct']} %** "
        f"({human_blocked}/{total})\n"
        f"- Celkem Blocked: {len(blocked_tasks)}\n"
        f"- Merged: {counts['Merged']}\n"
        f"- Done: {counts['Done']}\n"
        f"- Todo: {counts['Todo']}\n"
        f"- In Progress: {counts['In Progress']}\n",
        encoding="utf-8",
    )
    print(json.dumps(result, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
