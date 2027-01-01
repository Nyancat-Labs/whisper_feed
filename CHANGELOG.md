CHANGELOG
=========

Whisper's own history starts at 1.0.0. Everything below that is **Neo Feed's**,
kept because Whisper is a fork of it and the work is inherited rather than
replaced - but those are not Whisper releases, and the version numbers are not
Whisper's. See [`ATTRIBUTION.md`](ATTRIBUTION.md).

Unreleased
----------

1.0.9 - 3 January 2027
----------------------

- Whisper is in Android's Share menu: share a site's or a feed's address from
  your browser, pick Whisper, and Add source opens with it and looks for the
  feeds. Nothing is added until you tap one (GitHub #40).
- A source you add is fetched at once, and so is a pack from the feed library or
  sites from your bookmarks. A first source said "Nothing came back" until you
  tapped "Try again" or the next automatic sync ran.
- Read and skipped look different. With "Articles you have read" set to
  Grey out, a read article's headline turns grey, like a visited link, and its
  picture stays as it is; a source you skip still fades the whole card.
- With "Articles you have read" set to Hide, the page no longer moves while
  you read: an article you have read stays in place, greyed. The read ones go
  when you leave Whisper or pull down to refresh, and you come back to the
  article you were at, or the next unread one (GitHub #41).
- On the launcher page, a search typed on a keyboard with keys keeps its
  letters in order.
- Mosaic leaves less empty space above its wide articles, most of all with
  sources that have few pictures (GitHub #42).
- In the reader, a headline is no longer shown twice when the feed and the page
  write its signs in different widths, as Japanese sites do, and the lines of
  a long heading no longer run into each other.
- In the reader, pictures have their right size and are sharper on more sites, a
  comic is shown whole, and a picture that can't be loaded leaves no empty box.
- Photos inside an article no longer go missing on sites that put them in a
  gallery or behind a zoom button, and a comic told in pictures alone shows its
  pictures. Counts for articles fetched from now on.
- The reader no longer loses part of an article on sites that set its paragraphs in
  separate boxes, the BBC among them. Counts for articles fetched from now on.
- An article whose feed sends no headline shows the start of its text as one,
  where the card and the reader had an empty gap.
- The reader no longer shows a site's other headlines, its offer to subscribe or a
  podcast's own page in the article's place, and an article's picture is no
  longer a counter, a button or a newsletter banner.
  Less of a page's own furniture is left in the text: newsletter boxes, buttons,
  advert lines and notes meant for screen readers.
- A tap on an article on the launcher page or in a notification always opens
  that article. After Android had closed Whisper in the background, the one left
  open before could come back instead.
- A rare crash is gone: "Couldn't read row" while a sync cleared old articles and
  Whisper was searching or reading its articles.
- Turning the phone keeps the feed at the same part of the article, not at the
  top of it.
- That also holds when the phone is turned with an article open in the reader.
- A search is still there after Android has closed Whisper in the background,
  and choices in the filter sheet wait for Apply when the phone is turned or
  unfolded. A picture opened full screen stays open then, too.
- In a search, the keyboard goes away when you scroll the results and comes back
  when you tap the box. Turning the phone no longer brings it up, and typing on
  goes on at the end of the word.
- Arabic, Hebrew and other text written from right to left starts at the right,
  on the cards and in the reader.
- Screen readers hear which source a switch or tick box belongs to, and the
  picture at the top of an article has a name.
- "Set location" above the feed opens the Location page, not the front page of
  Settings.
- A feed with nothing in it stays on "Feeds that stopped working" until it has
  articles again; it left the list when its site answered "unchanged".
- After the phone's clock was ahead and has been put right, automatic syncs go
  on at once instead of waiting for that later time.
- With a sync server: a source the server keeps under another address is no
  longer subscribed twice after a restore on a new phone, or after signing out
  and in again; and one you delete here is deleted there too, instead of
  coming back at the next sync.
- In List and List with pictures, the source line opens the source only when
  you tap the name or logo itself, so quick taps meant for the article open
  the article.
- The weather row sends Open-Meteo your chosen place rounded to about ten
  kilometres instead of one, still plenty for the weather.
- Syncs on the charger overnight do less each run, so they finish: matching
  with the account no longer re-reads every matched article for each feed it
  asks, a feed it asked in the last half hour is not asked again until
  something new arrives, a feed still downloading a minute after the feeds'
  cut-off is left for next time, and full articles wait until the sync ends.
  A run stopped at eight minutes now says whether Android refused it the
  foreground.
- A FreshRSS server at home can be signed in to over plain `http://`: only a
  home address or home name (192.168.x, 10.x, 172.16–31.x, *.local, *.lan,
  *.home.arpa and the like) keeps http, with a red warning that the password
  and what you read cross the home network unencrypted. Every other address is still corrected to
  https, and feeds, articles and images are still fetched over https only.
- On a page that gives its article only to subscribers, the reader shows the
  part that is free; it could show the site's podcasts instead.
- On about one page in twenty the reader took another part of the page for the
  article: a menu, a list of interviews, a cookie notice. It now
  compares the text with the page's own title and description, takes the part
  the page marks as its article, or keeps the feed's summary.
- An article stored by an older version with only such other parts of the page
  is fetched again when you open it, instead of opening without text.
- An article that its page carries twice, once for a phone and once for a wide
  screen, is there once in the reader.
- An article whose feed sends only a picture opens with its text; the reader
  could show the picture and nothing under it.
- After signing out, a new server address can be typed again: the first letter
  went on to the username and password.
- Feeds removed on your sync server can be removed here too: under "Removed
  on the server" on the account screen, "Remove them here…" lists them with a
  tick box each. Nothing is removed until you confirm, articles you saved
  stay, and a sync still never removes a feed by itself (GitHub #14).
- With a FreshRSS account, a feed Whisper can't fetch on your phone (plain
  http only, a scraped page, a login kept on the server) now gets its
  articles from your FreshRSS server, instead of showing only its name
  (GitHub #33). The phone still fetches everything else itself, over https
  only; when the site works again, it takes over without doubles.
- With a sync server, articles now come from it: what your FreshRSS filters
  hide stays hidden, and a feed set to full content on the server isn't
  fetched again. The phone fetches any feed the server doesn't carry, and all
  of them when the server can't be reached. "Articles from your sync server"
  on the Account page turns it off (GitHub #23, #33).
- On mobile data with poor reception, a sync that runs out of time or loses
  the connection goes on from where it stopped at the next sync, instead of
  starting the same articles again. It also asks for fewer articles at a
  time, and once more when the connection drops.
- The launcher page no longer keeps its old windows when the launcher
  reconnects. They piled up behind the open one and used memory.
- Search is faster with many stored articles: it loads only what may match
  instead of every article.
- Adding a feed by its address no longer ends in a spinner that never stops
  (#40): a search cut off by Android starts again, a feed that is found shows
  at once, and a site that is slow or silent is given up on after a minute
  or so.
- The Account page shows the latest sync, background ones included, instead
  of the figures from when it was first opened.
- Saving what a sync server sends no longer reads through every unmatched
  article for each feed, and takes fewer steps.
- The launcher page's header no longer slides under the clock on some phones.
- Closing an article opened from the launcher page always lands on the feed,
  not on Settings or another screen left open in the app.
- The launcher page closes when the launcher asks it to; that request was
  not understood before.
- When no site answers a full-article download, usually because the phone
  has only just joined Wi-Fi, it is tried again after a minute or so instead
  of waiting for the next sync.
- The end of the feed no longer shows a long block of one source's articles
  when there are others to put between them.
- Changing a source and pressing Save during a sync no longer loses the
  change: a switch flicked while the source was still loading was undone, so
  "Keep this source on" could need two tries.
- After an update, the release's news is the first story in your feed, in
  your language: a lead card in Cards and Magazine, a wide tile in Mosaic, a
  row in the lists, under "Updates · Whisper". Tap it for all changes, after
  which it's gone, or put it away with the ×. Once per version, never after a
  fresh install.
- A feed, article or picture that redirects to an http address is fetched
  over https there, instead of failing.
- Changing your blocked words no longer deletes saved or pinned articles, or
  articles that only have those letters inside a longer word or a link.
  Taking a word off the list deletes nothing.
- What you change while a sync runs stays changed: a source switched off,
  renamed, moved to another category or removed, and an article saved,
  pinned, read or put away. The sync used to write back what it had read
  before.
- Restoring settings on another phone puts favourites, muted sources and what
  More and Less have taught on the right sources. Older backup files don't say
  which sources they mean, so from those these settings are left as they are.
- When your sync server stops accepting the sign-in, Whisper says so, in the
  feed, on the launcher page and in Settings, and keeps the account: feeds are
  still fetched on the phone, and what you read and save is sent once you sign
  in again. It used to sign you out without a word and forget those changes,
  sometimes only because the server's address or an error had "401" in it.
- Signing in to another sync server or account no longer marks this phone's
  articles read: they are matched again, by address, to the new server's. Two
  sources with one title, such as "News", are only taken for the same feed
  when they are of the same site.
- An unread article the sync server has thrown away stays unread here, and
  once everything is read on the server it is read here too. What you read or
  saved here before the server knew the article now goes up instead of being
  undone.
- Sources whose articles come from your sync server now get their logo, and
  lose articles older than your sync range once they go quiet, like those the
  phone fetches itself.
- A source that has stopped working is reported with a sync server too. The
  server only goes quiet about it, so once a source has been silent for longer
  than it usually is, the phone asks its site: three failures and it is under
  "Feeds that stopped working", as without an account. New articles it finds
  there are kept.
- Data sources says how many sources you have, under its title.
- "Sync now" or a pull while a full sync is already running lets that one
  finish, instead of stopping it and starting again.
- Going back from a source or an article to a search no longer opens the
  keyboard again.
- "Show all" in Read later brings the chosen "All" button back into view.
- When the sync server fails partway through a sync, the account page and the
  sync history say whether its articles had already come or your phone fetched
  the feeds itself.
- A source you cleared fills again at the next sync, also when you saved one
  of its articles or its articles come from your sync server. The same goes
  for a source you switch on again, and after choosing a longer sync range or
  unblocking a word.
- A saved article without a link no longer stops the sync with your server or
  the download of full articles.
- An article whose stored text was cut off, by a full phone or one switched
  off at the wrong moment, no longer crashes Whisper each time you open it. It
  shows what the feed sent and fetches the full text again.
- The filter sheet takes far less memory with many sources hidden, and a
  source that comes in while it is open no longer shows its neighbour's tick.
- Odd content no longer crashes the reader or the launcher page: a table cell
  with colspan 0, a picture list with odd sizes, a weather forecast without a
  temperature.
- The reader reads an article's text once and in the background, so scrolling
  stays smooth, and turning the phone keeps your place in the article.
- A mistyped address in Edit source no longer closes the app. The field says
  "That isn't a web address" and the page stays open.
- One odd address no longer stops a whole OPML import: that line is skipped,
  and Whisper says how many were. Addresses written as feed://site or
  feed:https://site, as other readers export them, now work everywhere.
- A feed address with a name and password in it keeps them when http becomes
  https, and one with http's own port (:80) works.
- A feed whose own site address is malformed is read, instead of failing
  whole.
- Articles from some Atom feeds open the article's page, no longer the entry's
  own file, and JSON feeds that list several authors show them.
- After the welcome screens, the sources you picked are fetched at once. A new
  reader started with an empty feed until the next scheduled sync.
- A backup, restore, import or export now finishes when you leave the page or
  turn the phone, and says how it went on whatever is open.
- A backup or export that could not be written says so, and the backup that
  was already there is kept. A restore says which part it could not read,
  instead of counting it as done.
- On the welcome screens, a restore that failed no longer counts as done, and
  one that found nothing or could not read the files says which it was.
- Turning the phone no longer ticks all three parts of a restore again.
- Exporting over an existing, longer file no longer leaves old text at its
  end.
- Android's own backup now works when you switch it on; until now neither
  switch did anything. Turning one on tells you what it copies and whether
  that leaves the phone. Google's backup gets your sources, settings and saved
  articles, and Whisper starts from them on a new phone. A direct transfer to
  a new phone takes everything but your sync sign-in.
- The About page draws letters for Neo Feed's authors, where it used to load
  four pictures from GitHub each time you opened it.
- PRIVACY.md now also lists the preview pictures of YouTube videos and every
  permission Whisper has, with what each is for.
- With read articles hidden, the feed no longer runs short: read ones took up
  places among the 500 newest it holds, so unread ones further down never
  showed.
- "Pin to the top" keeps an article there. It dropped out of the feed once 500
  newer ones had arrived.
- Feeds whose articles come without a link or an id, or that give them all the
  same link, as some podcasts and noticeboards do, show every article instead
  of only the newest. An article without a link opens in Whisper, also when
  you have articles open in the browser.
- Reading a story, or saying "Not interested", no longer brings up the same
  story from another source.
- "Forget everything" under What Whisper has learned shows hidden sources
  again, as it says. It left them hidden.
- Back closes a search, and Read later, before it leaves Whisper, in the app
  and on the launcher page.
- The feed, Read later, a search and one source's articles each keep a place
  of their own, instead of opening where another was left.
- An empty feed gives the right reason: everything is read and hidden, with a
  button that shows it again, or every source is kept out of All.
- Tapping a source in a search or in Read later shows all of its articles.
- The search in Read later looks through what you saved, and can go on in all
  articles.
- The "Updated …" line is there as soon as a list opens, so the articles no
  longer move from under your finger.
- Scrolling through Read later on the launcher page no longer marks articles
  read.
- Turning or unfolding the phone on Edit source keeps what you have typed and
  switched so far.
- In the feed library, Back closes an open pack before it leaves the library,
  a pack opens at its top, and its ticks stay when you turn the phone.
- Undo after deleting a source that was switched off brings it back switched
  off.
- "Look for a new address" on a broken feed always ends with an answer.
- The Launcher page notices at once when you have given Whisper permission to
  show over other apps.
- The reader shows what it used to leave out or garble: lists inside lists,
  numbering that starts at 5 or skips, pictures in tables, links, line breaks
  and pictures in headings and captions, and all pictures of sites that serve
  them through one resizing address.
- Words no longer run together after a heading, a list, a line or a picture,
  and in lists of terms; a bullet stands beside its words, a dividing line
  between its texts, and a quotation has one pair of marks. Emoji a site sends
  as pictures are characters again, in their sentence, and never an article's
  picture.
- Videos from Vimeo, privacy-mode YouTube and other players show in the
  article, and a video whose file is named the second way HTML allows plays.
- Accents are right in articles whose text names an old character set.
- The weather row shows the town you picked: its own weather and never the
  last town's, or its name while the weather is on its way. A request that
  fails is sent again, and the weather is looked at each time you open the
  feed, on the launcher page too.
- One press of Home closes the launcher page after an article you opened from
  it. The page also fills the screen when a launcher opens it for you, and
  "new since you last looked" counts what you saw there.
- "Sync now" on the Account page and a pull on the feed or the launcher page
  say so when the phone has no connection, and that the sync starts by itself.
  "Sync now" showed a spinner until there was one, which could be hours.
- An article you are reading is no longer removed by a sync because it became
  too old meanwhile. It goes at the first sync after you close it.
- An article that is a PDF keeps what the feed says of it, with the way to
  open it in the browser. With full articles on, its text was pages of signs
  nobody can read.
- Full articles are no longer downloaded ahead for sources you switched off,
  except those you saved, and a download of many no longer has the feed loaded
  again after each one.
- Breaking-news alerts, three a day at most, count your own day. It was the
  day in London, so in New York the next three could come from seven in the
  evening.
- "Why is this here?" knows of what you did to the article a moment ago, such
  as pinning or saving it.
- A feed that is sent very slowly no longer holds a sync up for minutes after
  its time is up.
- A card's summary no longer runs on into the photo's credit, link code and
  all, when the article comes from your sync server. Search and your blocked
  words leave the credit out too, and in the reader its link works.
- On a card, the words of a table and of a list of terms no longer run
  together, a numbered list keeps its own numbers, a short quotation its
  marks, and the words of share buttons are left out.
- In the reader, a list within a list starts further in, and a table's
  columns are as wide as their words need, in large text too. A table wider
  than the page moves sideways instead of breaking its words, with a shade at
  the side where there is more, and its empty columns are gone.
- A picture in a table, or with a caption further down the article, stays there
  when the card shows the same one: a diagram went, and its caption with it.
- The category chips work in Read later: tap one to see only what you saved
  from that category. Read later opens on All each time, whatever the feed
  shows. Above one source's articles, where the chips changed nothing, they
  are gone.
- On the page beside your home screen, a second quick Back is no longer lost.
- A pinned article says "Pinned" in the small rows of Cards and Magazine and
  in both lists too. There it only moved to the top.
- "What Whisper has learned" counts an article as seen only when it was on
  your screen. Those read on your sync server or by "Mark all read" counted
  too, so with "Fade sources you skip" on, a source could fade by mistake.
- "Sync now" and a pull say that you're offline on Wi-Fi without internet too.
- A switch or slider shows at once what a restore on the same page changed.
- A feed address an older version stored with http's own port (:80) works
  again by itself.

1.0.8 - 15 December 2026
------------------------

- **Whisper in ten languages.** French, German, Italian, Polish, Portuguese
  (Brazil and Portugal), Russian, Spanish and Ukrainian join English: the
  whole app, on a phone set to one of them, or for Whisper alone in
  Android's per-app language setting (Android 13 and later). The feed beside
  your launcher's home screen follows Whisper's language too, and changes as
  soon as you change it. Corrections are welcome on Weblate: **About → Help
  translate Whisper**.
- **Blocked words match whole words** in the headline, summary and author.
  "sport" no longer hides stories about transport or passports, or every
  article from a site with "sport" in its address.
- **Sync history says what a feed dropped**: "new 0 · 36 blocked" or
  "· 3 too old", instead of a bare "new 0".
- **Stop automatic backups** on the Backup page: cancels the daily backup and
  forgets the folder; backups already written stay.
- **FreshRSS:** new articles are matched feed by feed, on mobile data too, so
  reads and saves reach the server sooner; the full match is skipped when
  nothing waits for it; articles the server already marked read, or a server
  filter marks read, stay out of your feed. Whisper says what syncs with
  FreshRSS and what doesn't, and warns before you delete a feed the server
  also has.
- **Hide source** keeps the source out of All instead of switching it off.
- **Breaking-news alerts** ask for the notification permission, and a card
  says when notifications are off.
- **Statistics** count only articles that actually reached the screen.
- **Sources you switch off are cleared after a day.** Their articles, apart
  from saved and pinned ones, go 24 hours after switching off. A deleted
  source's articles go at once, and its line in Statistics with them.
- Deleting several sources at once keeps the articles you saved from them,
  as deleting one always did. Importing an OPML file puts a deleted source
  back with its saved articles.
- Whisper opens faster: about a fifth quicker to its first screen, from a
  start-up profile recorded on a real phone.
- Sorting by date starts with the newest first, and by title or source with
  A–Z; sort by source lists every source. Search follows the selected
  category, and no "Nothing matches" flashes while a category loads.
- Screen readers hear switches as one control, with their state.
- The feed no longer sits empty, saying "Nothing came back", while it is
  updating or loading, and a run of one source's articles no longer pushes a
  card days down the feed.
- A feed that hangs is given up after three minutes instead of holding the
  sync, and the launcher panel syncs only when the feed is out of date.
- When full articles can't be fetched because the connection is down, the
  articles keep their tries for the next run instead of using them up.
- Adding library feeds you already follow says "Nothing added" instead of
  "Added 0 sources".
- Fixes: weather and sunrise labels shrink to fit in every language; turning
  the phone no longer replays the splash screen; Back in landscape closes the
  article; backups no longer leave "(1)" copies; Your reading's legends wrap
  at larger text sizes.

1.0.7 - 29 November 2026
------------------------

- **Open articles with: In-app.** A third choice beside Reader and Browser:
  the page opens in a browser tab inside Whisper, with your browser's
  logins, and the close button brings you straight back. Also for single
  sources. Asked for by a reader.
- **One category at a time.** The category buttons now work like tabs: tap
  one to see only that category, tap it again for All. A chosen category is
  scrolled into view. Asked for on GitHub (#3).
- **Leave one source out of full articles.** With "Fetch full articles for
  every feed" on, a source's own switch is no longer greyed out: switch it
  off to skip that source.
- Whisper's feed and the launcher page keep the same place: scroll one, or
  open an article from the launcher page, and the other opens where you were.
- Back from an article opened on the launcher page now goes to Whisper's
  feed instead of dropping you on the home screen.
- From the launcher page, closing an In-app tab or the browser now returns
  to Whisper's feed too.
- **Fade stays Fade.** Reset in the filter sheet used to put "Articles
  you've read" back to Keep. It now only undoes a Hide set in the sheet and
  leaves Keep or Fade from Settings alone. Reported by a reader.
- The Back to top arrow now appears in the Mosaic layout too. Reported by a
  reader.
- Articles whose feed sends only a picture (GSMArena's reviews) no longer
  show "[IMG]" as their summary.
- Coming back from Settings no longer jumps the feed to an article you once
  opened a source from; it stays where you left it.
- Opening an article no longer flashes the one you read before it.

1.0.6 - 22 November 2026
------------------------

- A clearer sort icon, and Feeds that stopped working says when a feed
  answers but is empty.
- **Reset all settings** in Help, for when you can't find your way back:
  it asks first, and leaves your sources, saved articles and what Whisper
  has learned alone.
- **Feeds with stray code after their end** (Darknet, for one) are read,
  as browsers read them, instead of being reported as broken.
- **Sites that turn reading apps away** are named as such, on Feeds that
  stopped working and on Add source, with a button to open the feed in your
  browser and check for yourself.
- The new Material loading indicator everywhere, and the same rounded
  message box on every screen; the backup message is shorter.
- **Feeds written in Markdown** (Cyberspace, for one) show their pictures,
  bold text and ASCII art properly.
- **Feeds that stopped working** can be edited from there, and a source's
  page can preview its feed before you save a new address. Feeds that keep
  coming back empty are listed there too.
- **Backups keep each source's own settings**: full text, Show in All,
  switched off and Open articles.
- Breaking-news notifications carry the story's headline and arrive one at
  a time.
- **Open articles per source**: each source can open in the reader or the
  browser, whatever the setting for the rest.
- **Breaking-news notifications**, off unless you turn them on: one for each
  new story several of your News sources cover, at most three a day.
- **The reader** no longer shows "Related" and "Lire aussi" blocks, keeps
  tall pictures whole, drops the gaps left by empty ad slots, and gives the
  time once.
- **Photo posts** from feeds that attach pictures unusually now show them,
  and a file name is no longer used as a headline.
- **A sync server on your home network** gets a plain explanation instead
  of "nothing answered".
- **Sources, tidied**: a push-pin instead of the asterisk for pinning,
  the list drawn as one joined group like Settings, room above the + button
  for the last row, a Sort button of its own, and the ⋮ menu in three
  named groups with an icon on every entry.
- **Feeds that stopped working** have an Open website button, to see
  whether the site is still there.
- **About**: Contact us is three rows (Email us, Report a bug on GitHub,
  Report a problem), the version reads "Version 1.0.6 (build 7)", and the
  Ko-fi button says so.
- **Your reading** moves to Your data, which also gets a way to forget what
  Whisper has learned.
- **Lawnchair 16** lists Whisper as a feed without the debug menu; Help →
  Launcher page explains both ways.
- "Overlay background opacity" is now **Launcher page background**, and
  importing shows file icons rather than clouds.
- **Forget one source, or several**, under What Whisper has learned:
  the bin now clears what Whisper counted as well as More and Less, so a
  faded source stops being faded. Long-press to pick several. Faded sources
  say so.
- **"the verge.com" finds The Verge.** An address typed with a space or a
  capital is searched as an address.
- **Pictures from feeds that spell their addresses wrong** (Quartz, for
  one) now load.
- **Leaving Sources makes a removal final**, so "Removed …" no longer
  comes back on every visit.
- **The refresh indicator follows Material's design**: it follows your
  pull, then stays in one place near the top until the update ends.
- **Feed layout choices** read like the rest of Settings.
- **"Saved under …"** is easier to see when filing a new source.
- **Security tidy-up** after an audit: a developer-only preview screen is
  no longer packed into the app, the feed library no longer carries its
  original compiler's email address, and the app is about 265 KB lighter.
  How to report a vulnerability is in `SECURITY.md`.
- **One update indicator**: the one you pull down glides to the middle
  of the line under the category chips and stays there until the update
  ends, instead of jumping back over the weather tiles.
- **Adding a source tells you when you're offline**, or when the site
  didn't answer, rather than saying it has no feed.
- **Filing a new source says it saved**: "Saved under Tech" with a tick,
  and a Done button to finish.
- **Feed layout says what each choice looks like**, with a line under
  Cards, Magazine, List, List with pictures and Mosaic.
- **The back-to-top button gets out of the way** while you scroll down,
  and comes back when you scroll up.
- **Mosaic tiles have one button, ⋮, with Save inside it**, so the
  source's name has room, photos carry one disc instead of two, and
  headlines without a picture can run to three lines. A small mark shows an
  article is saved. Cards, Magazine and the lists keep their Save button.
- **Long-press an article for a preview**: the picture, the source, the
  whole headline and summary, with Open, Share and Save, without leaving
  the feed.
- **The article menu is grouped**, with the source's name at the top:
  sharing and pinning; More, Less and "Why is this here?"; and Not
  interested and Hide source.
- **Source names stay readable.** When the line under a headline is short
  of room, the category goes first, then the clock time and reading time,
  before the source's name is cut; and the time follows the name with no
  gap. Tiles without a picture in Mosaic are shorter, with their buttons on
  that line.
- **Fewer holes in Mosaic.** Before a wide lead story, a tile or two from
  just after it may move up to even out the two columns.
- **"Read today" counts what you read on this phone**, not articles your
  server marked read or a Mark as read in the filter sheet. Mark as read no
  longer counts in the reading statistics either.
- **The selected category chip shows a tick** instead of an underline;
  pull to refresh shows Expressive's loading indicator; the back-to-top
  button is the small size.
- **Folding or unfolding keeps an open search** open, with its words.
- **A tidier filter sheet.** It opens in one movement, starts below the
  status bar, and its buttons sit clear of the gesture bar. Every section
  is a card with an icon, open or closed. Sorting is two button groups in
  plain words: Date, Title or Source, then Newest first or Oldest first
  (A–Z or Z–A for names). Mark as read is one row, 1 h · 24 h · 48 h · All,
  each showing how many it would mark, and a choice that would do the same
  as another is left out.
- **Page titles never stop halfway.** Let go while a title is shrinking and
  it finishes opening or closing.
- **Short pages give a little under your finger**, like Android's own
  settings, instead of not moving at all.
- **FreshRSS in other languages:** its default folder ("Sans catégorie",
  "Sin categorizar" and so on) is no longer shown as a category.
- **Categories stay where you put them with FreshRSS.** Moving a feed to
  another category, or deleting a category, is now sent to your server; it
  used to be put back at the next sync.
- **Long page titles wrap onto a second line** instead of being cut off.
- **Sign out is red like Delete**, so everything that removes something
  looks the same.
- **Tidier screens throughout.** Page titles stay large and still when a
  page fits on the screen, instead of shrinking the moment you touch it,
  and long titles get smaller to fit rather than being cut off. Section
  headings, icons and text line up from page to page. Cards in lists share
  one colour, the main button on a page is filled, and a chosen chip looks
  the same wherever you choose one.
- **Expressive motion throughout.** The whole app, and the launcher page,
  now use Material 3 Expressive's theme: movement settles with a little
  spring, and buttons, ripples and progress indicators take Expressive's
  defaults.
- **Settings, the Expressive look (first part).** Page titles use the new
  flexible app bar. Each group of settings reads as one rounded block.
  Every page has the same margins. Short choices are buttons you can see
  and tap directly (Theme, Font, Article times, Article text size, Open
  articles in, Read articles), instead of a pop-up; longer lists keep the
  pop-up, now in the same style as every other dialog.
- **Licence and changelog, in the app's own look.** Both were web pages in
  grey and orange whatever your theme. The licence page also named Neo
  Feed's author and source; it now gives Whisper's, with Neo Feed and
  HomeFeeder credited as the projects it grew from. The changelog had
  stopped at 1.0.0 and now shows every release.
- **Backup and Restore, tidied.** Grouped by what you are doing: automatic
  backup, restoring (one button: tick sources, saved articles and settings,
  then choose the folder), moving to or from another reader, and Android's
  own backup.
- **Read articles stay readable.** They faded to 55%, text and all. Now the
  picture fades to about half and the text to 80%, which still meets
  Android's contrast guidance.
- **New Settings icons** that say what each page is: an RSS symbol for
  Sources, a lifebuoy for Help, a box for Your data (it stays on your
  phone; a cloud suggested otherwise).
- **Faster start.** The Whisper logo stayed up for at least 0.7 seconds on
  every launch; now 0.3.
- The top bar comes back when you switch to an empty category, and the Undo
  message no longer jumps down a line.
- **Fixed a crash** closing the filter sheet with the back gesture.
- **Headlines a step bolder** (SemiBold), in the feed and the reader, so
  they stand apart from the summary under them. Suggested by a reader.
- **A fifth layout, List with pictures.** List as before, with a small
  picture beside each headline. Plain List stays picture-free and downloads
  no pictures at all.
- The Ko-fi link goes to ko-fi.com/nyancatlabs, the page's new name.
- **About leads with Whisper.** The links at the top are Whisper's own;
  Neo Feed and HomeFeeder are rows under "Built on Neo Feed, and on
  HomeFeeder before it", beside the people who made them.
- **Buttons say what kind they are.** Reset and Dismiss are quiet;
  Delete, Sign out and Forget are red. They were all the same pink.
- **More icons that fit**: a map pin for the glance row's place, a speaker
  for volume-key scrolling, a person for the sync account, and others that
  were sharing a clock or a # with their neighbours. The feed's filter
  button became sliders, since it now sorts, filters and holds Dismissed.
- **Add a source by name.** Type "the potato" instead of an address and
  Whisper looks in its built-in library and tries the addresses the name most
  likely has (thepotato.ie, thepotato.com…), your country's first. No search
  service is asked. Searching your sources for one you don't have now offers
  "Find it to add", and the + button carries what you typed.
- **Settings, rearranged.** One long page became a short list, most used
  first: Appearance, Sources, Your feed, Reading, Fetching, Your data, Help
  and About, each
  saying what is inside and opening a page of its own. The three
  diagnostics rows moved behind one "Report a problem" row in Help.
  Every setting is where its name says it is; none was removed.
- Material 3 1.5 (beta, the Expressive release) under the hood, on stable
  Compose 1.12. Nothing should look different yet.
- **Design audit fixes** (see docs/DESIGN_AUDIT.md). In landscape, pages and
  the launcher panel now keep clear of a side navigation bar and the camera
  cutout. The last rows of Settings and Sources clear the gesture bar.
  TalkBack can now name the app's back-to-top button, "add tag", the
  reader's picture, and a card's source name. Settings headings grow with
  large fonts instead of being cut off. The built-in browser only takes
  over back while it has pages to go back through, so Android's back
  animation plays. The "Sync status" notification channel says what it is
  for.
- **Comments link** (a reader). When a feed says where an article is
  discussed, the reader ends with "Comments on news.ycombinator.com" (or
  whichever site). Hacker News is the main beneficiary: its link is the
  story, and the discussion was unreachable from Whisper until now. About
  one feed in five carries one; the rest show nothing extra.
- **Swipe a card right for "Not interested".** The article leaves the
  feed and is marked read, with Undo for a few seconds. The swipe is heavy
  on purpose: it only goes once dragged past 40% of its width, or a quarter
  with a hard flick, with a tick where it commits, so a thumb scrolling the
  feed won't set it off. Right only, because in the Lawnchair panel a
  leftward swipe takes you home. Also in each card's ⋮ menu, and as an
  action for TalkBack. Not on saved or pinned articles.
- **Dismissed.** Everything you've turned down that Whisper still holds is
  listed in the filter sheet, newest first, each with "Bring back".
  What Whisper learned shows each source's dismissals this week.
- **Every third dismissal from a source in a week counts as one "Less like
  this"**, so one swipe says little and ten say a lot.
- **Reading time.** "5h · 4 min" on cards and under the reader's headline,
  counted from the downloaded page, or from the feed's own text when that
  is the whole article. A feed teaser shows no time rather than a wrong one.
- Database version 29 (three new columns on articles), migrated in place.
- **Saved articles are in the backup.** The daily backup now writes a third
  file, `whisper-saved.json`, beside the subscriptions and settings, and
  restoring a folder puts your saved articles back. Moving between Play,
  F-Droid and GitHub means uninstalling, and until now that lost every
  Bookmark. Backup and Restore also has a "Restore saved articles" button,
  which reads the same file as Sources → Export bookmarks.
- **Switched-off sources are in the backup.** The daily backup only wrote
  the sources that were switched on, so one switched off for a while was
  missing from it. (They come back switched on: the subscriptions file is
  OPML, which has no way to say "off".)
- **Importing bookmarks no longer makes duplicates.** Sources → Import
  bookmarks added a second copy of any article the phone already had, and
  dropped articles whose source wasn't subscribed. It now marks the existing
  one as saved, and keeps the others under a hidden source, as Whisper does
  when you remove a source that still has saved articles.
- **Update notice for GitHub installs.** If you installed Whisper from
  GitHub, About now has a switch: *Check GitHub for new versions*. Off
  until you turn it on. Once a day Whisper asks GitHub for the latest
  release, and when there's a newer one it says so in About and with one
  notification, which opens the release page. It never downloads or
  installs anything itself. Play and F-Droid copies don't see the switch,
  because their stores already tell you.
- **How many new articles there are.** The line under the categories now
  says "Updated 12m ago · 8 new": the unread articles that have arrived
  since you last left the feed, counting only the tab you are on. Sources
  kept out of All count in their own tab. Nothing extra when there is
  nothing new. Suggested by a reader.
- **Tap a picture to see it full screen.** Pinch or double-tap to zoom;
  pull it up or down and it follows your finger, flick or pull to close, and Save it to Pictures or Share it. A picture that
  was also a link opens the picture now; the link is a button underneath.
  Saving is on Android 10 and later, where it needs no permission. Suggested
  by a reader.
- **Back to the new articles from the end of the feed.** With read articles
  hidden, coming back to the app (or opening the panel) at the empty end of
  the feed left you there, with the new articles out of sight above. It now
  goes back to the top when the end is all that is on screen. Reported by a
  reader.
- **Search puts the source first.** Searching "Wired" now lists Wired's own
  articles first, then headlines with the word in them, then summaries,
  newest first within each, rather than in feed order. A source can be found
  by its web address too, so "arstech" finds Ars Technica.
- **The headline once, not twice.** Many sites put a short line above their
  own headline, such as a category, a date or "Advertisement", and the
  reader kept the page's copy of the headline under its own. It now finds
  it a few lines down and takes it out, along with that short line.
- **Pictures that load as you scroll now show.** On sites such as IEEE
  Spectrum and SoraNews24 the reader drew a blank where each picture should
  be. Articles already saved get their pictures back too.
- **Pictures offered in several sizes load.** When a picture's address
  held a comma, as WordPress sites write them (`?resize=640,480`), the
  reader could pick a broken half of it and show the placeholder instead.
  Seen on SoraNews24, Gear Patrol, New Scientist, 9to5Google and TechCrunch.
- **Pictures kept for browsers without scripts come through.** Inverse's
  pictures inside its articles only exist in that form, and none of them
  survived into the reader.
- **xkcd shows the comic.** The reader preferred the page to the feed, and
  the page gave the site's footer instead of the comic.
- **A picture's credit leaves with the picture**, now also when the page
  sets the credit apart from it.
- **Whole articles from sites that split them.** Ars Technica and Wired set
  an article in several blocks with adverts between, and the reader kept
  only the largest. Ars articles lost up to eight opening paragraphs; one
  Wired review came through at a quarter of its length. The blocks are now
  joined first. Ars's one-line subtitle no longer comes along, though its
  feed carries it.
- **No pop-ups in the text.** Sign-in notices, "You're all set!" boxes,
  bookmark pop-ups and "Skip to content" links that pages keep hidden no
  longer come through into the article.
- **No leftover labels.** Lines that are only "Advertisement", "Sign up to
  newsletter", "Related articles" and the like are taken out.

These came from running the reader over 476 articles from 129 real feeds.

1.0.5 - 18 October 2026
-----------------------

- **Article text size.** Settings → Article text size, under Reading: Small,
  Default, Large or Larger. It sizes the article in the reader, headline and
  all, and leaves the feed as it is. Android's own font size still applies on
  top. Suggested by a reader, and the second person to ask.
- **A picture's credit leaves with the picture.** When the reader moves an
  article's opening picture to the top, a credit printed beside it (such as
  "Getty Images") no longer stays behind as a line of its own.
- **Bylines show the author's name.** A feed that gives its author as
  "staff@site.com (Name)" now reads just "Name".
- **No "Syncing" notice left behind.** One sync ended as the phone dozed and
  its notice stayed up for most of an hour with nothing running. Whisper now
  looks a minute after every sync, when the app or the launcher panel is
  opened, and every few hours, and takes down a "Syncing" notice no sync is
  behind. A sync that is running keeps its notice.
- **Saved articles, once read, are only in Bookmarks.** With read articles
  hidden, the saved ones stayed in the feed and gathered at the bottom. A
  saved article now leaves the feed once it is read, like any other, and
  stays in Bookmarks. Unread saved articles and pinned ones stay. Suggested
  by a reader.
- **The last articles can be scrolled past too.** With "mark read while
  scrolling" on, an article counts as read once it leaves the top of the
  screen, and the last few in the feed never could: there was nothing below
  them. With read articles hidden, they stayed. The feed now ends with a
  screen of space ("That's everything"), so they leave like the rest.
  Suggested by a reader.
- **Keep a source out of All.** A source's settings have a new switch,
  Show in All. Turn it off and the source still updates and still shows
  under its categories and in search, but not in the main feed. For a feed
  you want to read in its own corner. Data sources marks it "Not in All".
- **"Categories" throughout.** The source editor and the filter called them
  tags in one place and categories in the next.
- **Pictures and headlines, without the summaries.** Settings → Show
  summaries, under Feed layout. Off, Cards, Magazine and Mosaic keep their
  pictures and headlines and drop the text underneath. List already has no
  summaries. Suggested by a reader.
- **Times as a clock, if you prefer.** Settings → Article times: how long
  ago ("2h"), the time published ("14:32"), or both. Older than a week, the
  date stands in for the time. The 12- or 24-hour clock follows the phone.
  Suggested by the same reader.
- **The tour's highlight stays on screen.** Around a full-width card or the
  gear in the corner, two sides of the box ran off the edge of the display.

1.0.4 - 12 October 2026
-----------------------

- **Contact us, in the app.** About now opens with a Contact us section: the
  email address, the website, and where to file a bug report. Settings says
  it is there. Google Play asks news apps for exactly this, and turned 1.0.2
  down without it.
- **Every link in About can be seen.** The links under the app's name sat in
  a row that ran off the side of the screen, so the website, the fourth of
  them, only appeared after swiping. They now wrap onto a second line.

1.0.3 - 11 October 2026
-----------------------

- **Comfortable line length in the reader.** On a phone turned sideways or a
  tablet, the text keeps to about 75 characters a line instead of running past
  100. It scales with the text size.
- **Empty feeds have a button.** "No sources yet" offers *Add a source*,
  "Nothing came back" offers *Try again*, and "Nothing matches" offers *Show
  all*, instead of describing where to go.
- **Buttons say what they do.** Dialogs that act now confirm with the action
  itself, such as "Remove", "Rename" or "Forget everything", instead of "OK".
- **Deleting a category can be undone.** It happens straight away, with Undo on
  the message that follows, the same as removing a source. There is no
  question first.
- **Source cards lead with the name.** The site and categories sit under it
  ("science.org · Tech"). The full address is still on the source's own page,
  and on the duplicates view, where it is what tells two feeds apart.
- **"Show all" is readable on the duplicates banner.** Its buttons were in the
  page's accent colour, pale on the banner's own colour; they now use the
  banner's text colour.
- **No more "display over other apps" card in Settings.** It sat under
  Appearance for every reader without the permission and said feed items would
  not open, which was only ever true of the launcher panel. The permission is
  now explained in one place, Settings → Launcher page, where the panel is set
  up.
- **Stock tickers stay in full articles.** Investing.com puts each ticker in
  a hover-card wrapper whose name says "popup", and the article extractor
  threw anything named like that away as clutter, so "Goosehead Insurance
  Inc. (NASDAQ:GSHD)" read as "Goosehead Insurance Inc. ()". Words inside a
  sentence now keep their text whatever their wrapper is called. Articles
  already downloaded change when they are fetched again.
- **Source names show on narrow Mosaic tiles.** On a tile with no picture,
  the save and menu buttons shared the line under the headline and squeezed
  the source's name to nothing: "NEWS · · 2h". On a narrow tile they now sit
  under that line instead.
- **One library fewer.** The multidex support library is gone: since
  Whisper needs Android 8 or later, Android loads the app's code itself. Raised
  in F-Droid's review, where the build log warned about it.
- **The store description names the weather service.** The glance row's
  forecast comes from Open-Meteo, and the description now says so, so it is
  plain where that connection goes.
- **The FreshRSS match reports its real size.** Twice it said "<1 KB" for
  hundreds of items, because it read Android's count of everything the app had
  downloaded and that count had not caught up yet. It now counts what the
  server sends as it arrives.
- **Diagnostics no longer name articles.** A failed full-article download
  wrote the article's internal id into the report. The line no longer carries
  it, and the report blanks out any such id it finds, wherever it came from.
- **One language on every screen.** Whisper came with 28 languages from Neo
  Feed, none of them more than 13% translated, so a phone set to German showed
  a few German words on screens that were otherwise English. They are removed
  until full translations exist; until then the app is in English throughout.
- **FreshRSS matching is much faster on the phone.** Diagnostics showed the
  server answering a match in 2.5 seconds and the phone taking a minute,
  once nearly three, to file the answer: it saved each article's server id
  as its own database write, up to two thousand of them. A page of 250 is
  now one write. The history's "to send" also counts only what is actually
  going to the server, not every article newly matched.
- **Adding a feed can no longer run the phone out of memory.** A sync
  stops reading a feed at 10 MB, but adding one, checking it for https and
  the weekly look for new sources read it whole, however long it went on.
  An address that never stopped sending would have crashed the app. They all
  stop at 10 MB now.
- **The share sheet is titled properly.** It said "Where to Send?", a
  phrase written into the code where no translation could reach it. It says
  "Share", from the app's own strings.
- **The save button stays put when the "⋮" menu opens.** Opening a story's
  menu nudged the bookmark icon beside it sideways, and closing it moved the
  icon back.
- **Buttons on pictures can always be seen.** The save and menu icons over a
  photo had only a faint fade behind them and vanished on white or pale
  pictures. Each now sits on a small dark disc.
- **No stray space before the comma in the reader.** Some feeds end their
  author's name with a space, which showed as "Zhiye Liu , Tuesday". Author
  names are trimmed, and a blank one is treated as none.
- **The diagnostics report says why matching was slow.** The step that pairs
  FreshRSS's articles with Whisper's now reports how far back it started, how
  many it matched, how long it waited on the server (and its slowest page),
  and how long the phone took. One evening it took eight minutes where the
  night before it took half a minute, and the report could not say which side
  had slowed. Counts and times only, never what was matched.

1.0.2 - 5 October 2026
----------------------

- **F-Droid's scan passes.** F-Droid built 1.0.1 and then failed its scan
  for proprietary code: the launcher panel's classes were filed under
  Google's package name, so they read as Google's library. They are open
  code inherited from Neo Feed, and they are under Whisper's own name now.
  Nothing else changes; the panel speaks to Lawnchair exactly as before.

1.0.1 - 5 October 2026
----------------------

- **F-Droid can build it.** F-Droid deletes every line that sets a signing
  key before it builds; one such line in the build file ran over three, and
  the deletion left the file broken. 1.0.0 never built there.
- **Signing in is two steps**: the server's address, then the username and
  password, so a password manager fills the right fields.
- **A backup folder is asked about before it is written to.** Choosing one
  that already held a backup replaced it with the new install's empty one;
  it now offers Restore, Replace or Cancel, and every backup keeps the copy
  it replaces as `.previous`.
- **The reader** puts the card's picture on top rather than a site's logo,
  and drops a site's own "By / Published / Updated" lines from the top.
- **Background syncs are lighter.** Android keeps a sync it starts in the
  background at the slow end of the phone, and one night's ran into its
  eight-minute stop. In the background a sync now spends at most half its
  time on feeds and matches a quarter as much with the account; what it
  leaves, the next sync takes up, and one begun on screen does it all.
- The store title is "Whisper: RSS Reader", and the About page names
  Nyancat Labs.

1.0.0 - 4 October 2026
----------------------

First Whisper release, from Nyancat Labs.

Rather than list several hundred commits, the position is documented where it
is maintained:

- [`ROADMAP.md`](ROADMAP.md) - every section, what is built, and what was left
  undone on purpose
- [`docs/AUDIT_2026-09.md`](docs/AUDIT_2026-09.md) - the security, correctness
  and performance audit, and the four items it left open

Two things are repeated here so a release note cannot be read as more than it
is: **sync is supported with FreshRSS only** - proven against a live server
with 114 feeds, on a phone and a tablet at once - and **there are no
instrumentation or screenshot tests**: the 1066 unit tests cover logic, and
every on-device check has been manual.

---

Inherited from Neo Feed
=======================

1.9.0 (09.11.2025) +200 Commits & +30 Translations
------------

### Function

- Add: Options to export/import bookmarked articles
- Add: Google GSA bridge
- Fix: Crash on creating ConfigurationOverlayController
- Fix: Fix and improve OPML export/import logic
- Fix: Overlay's bookmark icon coloring
- Fix: Reload event from the dropdown menu
- Fix: Manual syncing
- Update: Split ArticleViewModel to ArticleViewModel, ArticleListViewModel & SortFilterViewModel
- Update: Rebase all viewmodels to be state-based
- Update: Replace deprecated test libraries
- Update: Replace FeedArticle with Article (DB)
- Update: Replace legacy FeedItem calls with the new embedded entity
- Update: Lazy composition of slide pages
- Update: Make all non-flow database calls suspend
- Remove: Double permission declaration in manifest (credits @thePrivacyFanatic)
- Remove: Unused aidl files

### UI/UX 

- Add: Permission dialog to enable draw over other apps (should fix usage on Lawnchair - credits @thePrivacyFanatic)
- Add: Bookmark button to article page
- Add: Sort/filter sheet for the launcher layout (as incomplete)
- Add: Support for predictive back gesture
- Add: Option to disable dynamic color
- Add: Option to see bookmarks in xml views
- Add: Tags filter
- Update: Revamp sort/filter sheet layout 
- Update: Separate enabled/disabled sources list
- Update: Replace source item's delete button with an enabling switch
- Update: Revamp button and chip layouts
- Update: Padding pages on showing keyboard
- Update: Revamp source edit page

1.8.0 (23.04.2025) +40 Commits & 10 Translations
------------

### Function

- Update: Revamp viewmodels and repositories applying separation of concerns
- Update: Make prefs real delegates
- Update: Restructure the project into 5 main packages
- TargetSDK 35

### UI/UX

- Add: SortFilter sheet to the articles page
- Fix: Back handling on edit and add feed pages
- Update: Replace removed MD icons with Phosphor icons
- Update: Fix background color of the navigation suite
- Update: Make UI wide screens friendly & navigation adaptive

1.7.2 (17.12.2024) +30 Commits & 5 Translations
------------

### Function

- Add: Option to open feed in WebView
- Update: Re-sync source after relevant update
- Update: Make FullTextWorker unique
- Update: PullToRefreshLazyColumn based on PullToRefreshBox
- Update: Replace deprecated usage of systemUiVisibility

### UI/UX

- Add: Parsing much more and improve existing HTML-tags
- Fix: Placeholder icons visibility on black backgrounds
- Fix: Applying dark/light system bars
- Update: Revamp pref layouts
- Update: Revamp About page
- Update: Improve UI paddings

1.7.1 (17.08.2024) -10 Commits & 1 Translations
------------

### Function

- Fix: Crashing offline reader on certain systems
- TargetSDK 34

### UI/UX

- Add: Black themes
- Update: Selection dialog layout

1.7.0 (15.08.2024) +120 Commits & +10 Translations
------------

### Function

- Fix: Make sure that DataStore is single
- Fix: Restarting app
- Fix: Over-composition of dialogs in SourcesPage
- Fix: Feed sorting by time
- Update: Use Flow for articles in overlay
- Update: Revamp NavigationManager to use args-safe NavRoute
- Update: Inject repos and client
- Update: Migrate DI from KodeIn to Koin
- Update: Use Kotlin generator in Room
- CompileSDK 35
- Kotlin 2.0
- Dependency Catalogue

### UI/UX

- Add: Bookmarks filter to OverlayPage
- Add: Pref to remove duplicate articles
- Add: Main pager with Feed, Settings & Feeds
- Add: Scroll to top button
- Add: Hint if no articles are present
- Add: Transparency & collapsable app bar
- Add: Share button as action to articles
- Fix: Applying updated Overlay theme
- Fix: Theming system
- Update: App icon
- Update: Use favorite instead of bookmark icon
- Update: Revamp preferences, articles and feed layouts
- Update: BookmarkItems use same layout as normal articles
- Update: Revamp & unify overlay layouts (xml & composable)
- Update: Overlay menu popup animator
- Remove: BookmarksPage
- Remove: Card background pref (for now)

1.6.0 (XX.XX.2023) Y Commits & Z Translations
------------

### Function
- Add: Bookmarks page
- Fix: Opening links from article page
- Fix: Editing disabled Feeds
- Update: CompileSdk 34

### UI
- Add: Dynamic-theming
- Add: Monochrome app icon
- Fix: StatusBar color
- Fix: About page shortcuts
- Update: Revamp Preferences & About pages
- Update: Article card layout
- Update: Return to top FAB color to match theme
- Update: Revamp all item components
- Update: Use Phosphor icons instead of Material
- Update: Drop Compose Material for Material3

### UX
- Add: Share & open-in-browser buttons to article view
- Add: Bookmark button to article cards
- Fix: Showing real state of Switches e.g. in EditFeedPage
