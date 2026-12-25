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
- Commits (14 December 2026): author is the owner's GitHub noreply identity (set `git config user.name` / `user.email` in the repo at the start of a cloud session; the email must end in @users.noreply.github.com). Commits and tags are not signed (the owner, 25 December 2026): also set `git config commit.gpgsign false` and `git config tag.gpgsign false` in the repo, as a cloud session's own key isn't the owner's and shows as "Unverified". No Co-Authored-By or Claude-Session lines, and no AI vendor or model names in messages or tracked files: the README says once that Whisper is made with AI coding assistance.

## Project documents (top of the repo)
- README.md: what the project does now, main files, how to run it.
- ROADMAP.md: plans, context and ideas (open items live in Szept). BUILDLOG.md: dated entries of what was done and why.
- Read all three at the start of each session and summarise where we left off in 2-3 lines. Update them after each completed step.
- Commit after each working step with a short, clear message. Keep secrets out of code and logs (.env, listed in .gitignore).
- Screenshots and files I send are files too: save each into archive/screenshots/ (non-images: archive/files/) named YYYY-MM-DD-HHMM-what-it-shows.ext.

## Szept (the task list)
Open items for this repo live in Szept, a private task list reached through the Szept connector; Szept project: "Whisper". The full Szept rules come from the owner's own Claude settings, not from this repo; follow them. If they aren't loaded in a session, ask before adding items.
- Test rounds (14 December 2026, replaces the 22 November and 7 December rules from the build after 961098f): one build per round, frozen once sent (new fixes wait for the next build unless urgent; say so, and that it restarts testing). One Szept card per build, "Test build <hash> – <what's in it>", tag build-test: the owner's quick visual steps (about 5; T1 is always "About ends in <hash>") and the rig's deep steps (R1, R2 …), which the home-server session runs on the test phone from docs/ADB_PLAN_<hash>.md and reports on that same card. No ADB plan on the owner's phone unless asked for; where a step needs the Pixel 10 (owner, 15 December 2026), the laptop session drives it over ADB with the owner, as on 14 December (#771). Rig jobs go through the rig watcher (docs/RIG_WATCHER.md). The round ends when both sections pass; then the next build or the release. Details in docs/HANDOVER.md ("One build, one card, two testers").

## The old review board (frozen)
The preview review sheet, https://claude.ai/artifact/ErrU1RDxYbTrd6nU2rowRk, is read-only history since 22 November 2026: issues 1-132 and build tests up to build 21. Don't write to it or build another board. Old card numbers ("board 56") stay as names in Szept titles, ROADMAP and BUILDLOG.
