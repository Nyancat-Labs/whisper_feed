---
name: wrap
description: End-of-session wrap for Whisper. Use when Def says "wrap", "/wrap", "wrap for today" or "wrap up": make sure nothing is left only in the chat or the container, then give a short report of what was done, what waits for Def and what is next for Claude.
---

# Wrap for the day (Whisper)

Run every step, in order. Keep the report short, in Irish/UK English, leading with the answer.

## 1. Nothing left in the container
- `git status --short`: commit anything that belongs in the repo with a short, clear message.
  Leave out `archive/` (gitignored, holds the owner's phone screenshots), `keystore.properties`,
  any `.p12`/`.jks`, `.env`, and build or cache output. If an untracked file isn't yours to
  commit, add it to `.gitignore` rather than deleting it, or ask.
- Push the session branch: `git push -u origin <session branch>` (retry network errors).
- Confirm with `git ls-remote origin refs/heads/<session branch>`: it must match `git rev-parse HEAD`.
- **Main:** push to main only if the full suite passed AND Def has verified a preview with
  those changes AND nothing is waiting on Def's release decision (CLAUDE.md, HANDOVER).
  Otherwise say "main waits for …" in the report.

## 2. Documents up to date
- **BUILDLOG.md:** a dated entry for each step finished this session (what and why, tests run).
- **docs/HANDOVER.md:** the "Current preview" block says what's in the latest preview, what's
  on the branch since, and what's open, so the next session can start cold.
- **ROADMAP.md:** plans, context and decisions only. Never hand-copy open items; Szept owns them.
- If any of these changed, commit and push again (back to step 1).

## 3. Szept up to date (project "Whisper")
- Every job finished this session: `complete_reminder` with done, tested, not_tested and undo filled in.
- Every follow-up, finding, decision or job for Def raised in the chat has its own item
  (`kind`, `priority`, `slot` and `plan`, `detail`, and a `claude_prompt`). Nothing may live
  only in the chat.
- A preview sent to Def has its "Test build <hash> – …" item (tag build-test, T1 "About ends in <hash>").
- Items that are now blocked have `blocked_by` or `waiting` set.
- `list_questions`: answer anything still open with `add_comment_reply`.

## 4. Report to Def
Three short groups, each line naming the Szept number:
- **Done:** what finished this session, with commit hashes for code.
- **Waiting for you:** Def's jobs, soonest first, with their dates (his slots: hands-on
  Saturday 10:00, computer Saturday 19:00).
- **Next for me:** Claude's next job and what it waits on.

End with the last pushed commit and "tree clean". If something couldn't be done (a push
refused, a tool unavailable), say so plainly, with what's needed from Def.
