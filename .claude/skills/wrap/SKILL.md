---
name: wrap
description: End-of-session wrap for Whisper before /clear or closing the session - check that git, the project docs and Szept match what was done this session, fix gaps, push, then give one short report ending "Ready. Type /clear." Use when Def types /wrap or says "wrap", "wrap for today", "wrap up" or "prep for clear".
---

# /wrap: Whisper, end of session

Based on Def's server /wrap (16 Nov 2026, Szept replaced the boards on 22 Nov), cut to what
this repo and its cloud sessions need. The HPPLG8 steps (szept-sync, roadmap-check,
chapter 15, memory files) belong to the server and are left out here.

Claude can't run /clear itself, so this ends by asking Def to type it. Work through the steps
quietly, fixing what you find, then give ONE short report. Don't ask questions unless
something is truly ambiguous. This is paperwork only: no builds sent, no releases, no
changes to live systems (Play, F-Droid, Weblate, GitHub settings).

## 1. What changed this session
List for yourself every change, decision and finding from this conversation: commits, files,
previews built or sent, Szept items, things Def did ("posted the reply on #30"), and promises
made ("I'll build the preview once A and B pass").

## 2. Git: nothing left in the container
The container is reclaimed when the session ends; anything not pushed is lost.
- `git status --short`: commit what belongs in the repo with a short, clear message. Never
  commit `archive/` (gitignored; holds the owner's phone screenshots), `keystore.properties`,
  `.p12`/`.jks`, `.env`, or build and cache output. If an untracked file shouldn't be committed,
  add it to `.gitignore` rather than deleting it, or ask.
- Push the session branch (`git push -u origin <session branch>`; retry network errors), then
  confirm `git ls-remote origin refs/heads/<session branch>` matches `git rev-parse HEAD`.
- **Main:** only if the full suite passed AND Def has verified a preview with those changes
  AND nothing waits on his release decision (CLAUDE.md, HANDOVER). Otherwise report "main
  waits for …".
- Scratchpad: anything there worth keeping goes into the repo or `archive/`; the rest dies
  with the container.

## 3. Project docs
- **BUILDLOG.md:** a dated entry for each change: what, why, tested / not tested, undo.
- **docs/HANDOVER.md:** the "Current preview" block says what's in the latest preview, what's
  on the branch since, and what's open, so the next session can start cold. This is the
  handover; the next session reads it first.
- **ROADMAP.md:** plans, context and decisions only. Open items live in Szept (its "Open in
  Szept" block is written nightly), so remove any hand-written line for something finished.
- **README.md:** still describes how things work now (new scripts, commands, languages).
- If any of these changed, commit and push again (back to step 2).

## 4. Szept (project "Whisper")
- Every job finished this session: `complete_reminder` with done, tested, not_tested and undo.
- Every new open item, follow-up or promise has its own item: project, kind, priority, slot,
  plan, detail and a `claude_prompt` (Claude's own: kind claude). Nothing lives only in the chat.
- A preview sent to Def has its "Test build <hash> – …" item (tag build-test, T1 "About ends
  in <hash>").
- Blocked items have `blocked_by` or `waiting` set.
- `list_questions`: answer each with `add_comment_reply`; read Def's notes on items touched.
- Decisions Def answered Yes: acted on, or a note on the item saying when.

## 5. Live state (read-only)
- Background shells and session-only reminders end with the session. If a result still
  matters (a long build, a check owed "in an hour"), make sure a Szept item or a scheduled
  task covers it.

## 6. Report (short, Irish/UK English, few emoji)
- **Done:** one line per area, with Szept numbers and commit hashes.
- **Fixed during wrap:** gaps found and closed.
- **Waiting on Def:** his jobs, soonest first, with dates (his slots: hands-on Saturday 10:00,
  computer Saturday 19:00) and the exact command where there is one.
- **Next for Claude:** the next job and what it waits on.
- Then the last pushed commit and "tree clean", and on its own line: **Ready. Type /clear.**
