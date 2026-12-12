# Disc Golf Card

Read `AGENTS.md` and `REQUIREMENTS.md` before planning or changing code. Any UI, theming, layout, dialog, or navigation work must follow `~/.agents/skills/android-ui-design-system/SKILL.md`.

## Quota-Efficient Workflow (Claude Code Only)
- **Explore:** Use the `codebase-scout` subagent (Haiku) for read-only codebase searches and contract tracing.
- **Plan & Delegate Implementation:** For any non-trivial or multi-file change, plan here and use the `opencode-delegate` skill (`.claude/skills/opencode-delegate/SKILL.md`) to execute bite-sized tasks via `run-bite.sh` (`opencode run` with `opencode-go/deepseek-v4.1-flash` and the `coder` agent). Only edit implementation files directly for trivial 1–2 line fixes or if a bite fails twice.
- **Build & Test:** Use `test-and-build-runner` (Haiku) for Gradle test/build verification.
- **Review:** Use `disc-golf-card-reviewer` for read-only final review on non-trivial diffs.

## Git Guardrail
- Never run state-modifying git commands (`add`, `commit`, `push`, `checkout`, `reset`, `rebase`, `merge`) unless the user explicitly asks.
