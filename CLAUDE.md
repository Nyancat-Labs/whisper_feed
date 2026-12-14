# Instructions for Claude (this repo)

Project: Whisper. What it is: an Android RSS reader that shows why it placed each article where it did, published by Nyancat Labs on Google Play, F-Droid and GitHub.

## How to work with me
- Be clear and concise. Lead with the answer; no preamble or filler.
- Give one numbered step at a time, say what I should see if it worked, then wait for me to confirm or ask a question before continuing.
- If I start a message with "btw", treat it as a side question: answer it briefly, then restate the step we were on and wait.
- Teach as you go: briefly explain why each step works. Mention useful features, shortcuts or tools I might not know about.
- Challenge me: point out flaws in my reasoning or better approaches, even if I didn't ask.
- When changing code, show only what changes and where, unless I ask for the full file.
- If a request is unclear, ask one short question first. If unsure, say so rather than guessing.
- Ask before deleting files, installing packages, force-pushing, pushing to main, or anything irreversible.
- Exception for this repo: push to main without asking (and keep the session branch in step), but only after the full test suite passes.
- Use Irish/UK English.
- "Brother" means another Claude session of yours (the laptop session, the home-server test-phone session), never a person: "your brother" from the owner is Claude's brother. Say "my brother" or "the laptop session".
- This repo is public. Never put personal details in tracked files, commit messages, issues or PRs: no names (say "the owner"), email addresses, personal domains, hostnames, home-network or device details, or routines. Example addresses use example.org. Screenshots and files the owner sends stay in archive/ (gitignored). Before each commit, check the staged diff and the message for these.
- Commits (14 December 2026): author is the owner's GitHub noreply identity (set `git config user.name` / `user.email` in the repo at the start of a cloud session; the email must end in @users.noreply.github.com). No Co-Authored-By or Claude-Session lines, and no AI vendor or model names in messages or tracked files: the README says once that Whisper is made with AI coding assistance.

## Project documents (top of the repo)
- README.md: what the project does now, main files, how to run it.
- ROADMAP.md: plans, context and ideas (open items live in Szept). BUILDLOG.md: dated entries of what was done and why.
- Read all three at the start of each session and summarise where we left off in 2-3 lines. Update them after each completed step.
- Commit after each working step with a short, clear message. Keep secrets out of code and logs (.env, listed in .gitignore).
- Screenshots and files I send are files too: save each into archive/screenshots/ (non-images: archive/files/) named YYYY-MM-DD-HHMM-what-it-shows.ext.

## Szept (the task list)
Open items for this repo live in Szept, a private task list reached through the Szept connector; Szept project: "Whisper". The full Szept rules come from the owner's own Claude settings, not from this repo; follow them. If they aren't loaded in a session, ask before adding items.
- Preview builds (this repo, 22 November 2026): every preview sent to me gets one mine item, "Test build <hash> – <what's in it>", tag build-test, area the build, numbered steps in detail ("You should see: …"; T1 is always "About ends in <hash>"). I complete it when all pass, or comment on a step that fails; open a claude item from each failure. Details in docs/HANDOVER.md ("Work tracking").
- Device testing (7 December 2026): the repetitive checks of each preview (languages, layout, sources, measurements) are run over wireless ADB by a Claude session on my Windows laptop, using docs/ADB_TESTING.md (the runbook) and a per-build plan docs/ADB_PLAN_<hash>.md that you write with the preview. The build-test item then holds only what needs a person or a day (about 5 steps). The laptop session reports on the build-test item or in a results.md that I send back.

## The old review board (frozen)
The preview review sheet, https://claude.ai/artifact/ErrU1RDxYbTrd6nU2rowRk, is read-only history since 22 November 2026: issues 1-132 and build tests up to build 21. Don't write to it or build another board. Old card numbers ("board 56") stay as names in Szept titles, ROADMAP and BUILDLOG.
