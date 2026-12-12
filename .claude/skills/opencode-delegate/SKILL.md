---
name: opencode-delegate
description: Plan changes in Claude Code and execute them in bite-sized steps via OpenCode (DeepSeek v4.1 Flash) to conserve Claude quota. Use for any non-trivial implementation, refactor, or multi-file change, or when invoked with /opencode-delegate.
---

# OpenCode Delegation Workflow (Quota-Efficient)

## Role Split & Quota Rules
- **Claude Code Desktop (you):** Scout, design, split work into small bites, write self-contained bite briefs, invoke `run-bite.sh`, inspect diffs, and run final review.
- **OpenCode (`opencode-go/deepseek-v4.1-flash`, agent `coder`):** Executes all implementation edits one bite at a time.
- **Do not edit source files yourself** during delegated work unless an edit is trivial (1–2 lines) or the same bite has failed twice.
- **Keep context lean:** Never read full logs in `.claude/tmp/logs/` unless a bite fails; rely on `run-bite.sh`'s compact stdout summary and targeted `git diff -- <files>`.

## Phase 1 — Scout & Plan
1. Use the `codebase-scout` subagent (Haiku) or targeted `Grep`/`Read` calls to collect exact file paths, line numbers, symbol names, and data/UI constraints.
2. Decompose the task into ordered **bite-sized tasks** (`B1`, `B2`, …), each touching **1–3 files max** (split by layer: schema/entities → repository/logic/tests → ViewModel/UI → navigation/wiring).
3. Write the complete plan to `.claude/tmp/plan.md` and present a concise summary to the user for approval before executing (unless the user already approved the plan or asked to proceed immediately).

## Phase 2 — Execute Bite by Bite
For each bite `B<N>`:

1. Write a self-contained brief to `.claude/tmp/bite-<N>.md` using this template:
   ```markdown
   # Bite <N>: <Short Title>

   ## Goal
   <1-2 sentences describing exactly what to implement.>

   ## Files to Modify
   - `path/to/File.kt` — <exact symbols, signatures, and behavior to add/change>

   ## Do Not Touch
   - Any file not listed above (explicitly call out tempting neighbors if relevant).

   ## Requirements & Edge Cases
   - <Exact constraints, nullability, wrap-around/deduplication rules, etc.>
   - <For UI files: read `~/.agents/skills/android-ui-design-system/SKILL.md` and `REQUIREMENTS.md`; use `ui/theme/Components.kt` and `res/values/strings.xml`.>
   - <For data/backup files: preserve `BackupJson.decode` backwards compatibility, Room migrations + `app/schemas/` export, and no destructive fallback.>

   ## Verification
   - Expected check: `<gradle command or compile check>` (run automatically by `run-bite.sh` if `--verify` is passed).
   ```

2. Run **one bite** via Bash using `run-bite.sh` (pass `--file` for any reference files Flash needs to inspect immediately, or let `coder` read them):
   ```bash
   bash .claude/skills/opencode-delegate/scripts/run-bite.sh \
     --task .claude/tmp/bite-1.md \
     --verify "./gradlew :app:compileDebugKotlin"
   ```
   - Use `--verify "./gradlew testDebugUnitTest --tests '<pattern>'"` when unit tests apply.
   - Omit `--verify` only on intermediate bites that cannot compile standalone until the next bite.
   - Override model with `--model opencode/deepseek-v4.1-flash-free` if the user asks for the free tier.

3. Check `run-bite.sh`'s stdout summary and run `git diff -- <touched files>` if needed to verify scope and correctness before proceeding to `B<N+1>`.

4. **Retry Policy (Max 2 Attempts):**
   - If a bite fails (OpenCode error or `VERIFY: FAIL`), read the relevant log tail in `.claude/tmp/logs/` and `git diff`, write `.claude/tmp/bite-<N>-fix.md` containing the exact error and concrete fix instructions, and run `run-bite.sh` once more.
   - After **2 failed attempts** on the same bite, stop delegating that bite and either fix it directly or ask the user.

## Phase 3 — Final Verification & Review
1. Run full verification via the `test-and-build-runner` subagent (`./gradlew testDebugUnitTest assembleDebug`).
2. For non-trivial changes, run the `disc-golf-card-reviewer` subagent (read-only) on the final diff.
3. Report a concise summary: bites completed, verification command + results, and review verdict.
