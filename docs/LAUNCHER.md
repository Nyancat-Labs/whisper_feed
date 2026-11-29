# Whisper on your launcher's home screen (optional)

Whisper can occupy **Lawnchair's left-most page** — the slot the Pixel Launcher
reserves for Google Discover.

```
Home screen → swipe right → Whisper
```

It is a genuine native launcher overlay, **not** a home-screen widget, and it
is the same app: the panel and the app window are deliberately identical, with
the same layouts, cards and gestures. They keep one place between them:
scroll either and the other opens where you were, and Back from an article
opened on the panel lands on Whisper's feed at that article.

**You do not need this.** Most people installing a reader want a reader, and
Whisper is one whether or not a launcher ever asks it for a page. The setup
lives on its own screen in Settings and is written as an offer rather than a
step you have missed.

Lawnchair has listed Whisper as a feed provider since October 2026. It works
with Lawnchair and, very probably, its forks — they inherit the same
`FeedBridge`, though nobody has tested one. The Pixel Launcher cannot do this
and never will: it is hardwired to Google's own app, with no public API and no
setting. [`ROADMAP.md`](../ROADMAP.md) has the launcher-by-launcher position under
*Replacing Discover: what is actually possible*.

See [Setting it up](#setting-it-up) below.

## Setting it up

Lawnchair only accepts feed providers on a hardcoded package whitelist.
Whisper's addition was merged into Lawnchair's `16-dev` branch on 24 October
2026 ([#7399](https://github.com/LawnchairLauncher/lawnchair/pull/7399)), so
Lawnchair releases built after that need nothing more. On earlier versions,
unlock Lawnchair's debug menu and turn the check off:

1. Open the App Drawer, tap the search field, type `/lawnchairdebug`
2. Open Lawnchair Settings — a build icon appears in the overflow — and go to
   **Debug menu**
3. Enable **Ignore feed whitelist**
4. In **Home screen settings → Feed provider**, select **Whisper**

No root, LSPosed or Shizuku required. The mechanism is documented in
[`UPSTREAM_NOTES.md`](../UPSTREAM_NOTES.md) §3, and the whitelist request that
Lawnchair accepted is in [`docs/LAWNCHAIR_WHITELIST.md`](LAWNCHAIR_WHITELIST.md).

## Granting "Display over other apps"

Needed to open articles you tap from the launcher panel — the feed renders
without it, but taps do nothing. Whisper does not use it to draw anything;
holding it is what exempts the app from Android's background-activity-launch
restriction.

Whisper explains this on **Settings → Launcher** rather than demanding it on
launch. On a sideloaded build the toggle may be greyed out, because Android
restricts sensitive permissions for apps not installed from a store — unblock
it via **Settings → Apps → Whisper → ⋮ → Allow restricted settings**, then
grant it.
