# Agent Instructions (Codex)

This project also defines shared agent rules in `CLAUDE.md`.

You MUST read and follow `CLAUDE.md` as part of your system instructions.
If there is any conflict:
- CLAUDE.md defines shared project conventions

Do not ignore or partially apply `CLAUDE.md`.

## Active TypeScript migration
Read .homeai/ROUTING.md before working. Use local checks first and delegate suitable tasks to the specified local models before requesting remote reasoning. Work in src/ and ui/web. Use npm run verify. Keep the Kotlin comparison fixture independent.
For autonomous runs use homeai-quota, read .homeai/PROGRESS.md and run the remote snapshot checks in .homeai/ROUTING.md. Do not stage other ongoing work.
Before code or rule search, use the shared ThinkPad search through `python C:\work\HomeAi\search.py search marias "<query>" --limit 5`. After source changes, run `search.py index` and `search.py embed` before handoff. This applies to Codex, Copilot and future coordinators.
