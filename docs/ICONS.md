# Icons and images

Every icon and image in the app, where it came from, and every place the
app uses it. Written by `scripts/icon-index.py`; `IconIndexTest` fails
when this is out of step with the code. To change an icon everywhere,
change its file (one place); to swap which icon a place shows, the
places are listed below. Line numbers drift: re-run the script after
moving code about.

    python3 -I scripts/icon-index.py <@phosphor-icons/core 2.1.1> <@phosphor-icons/core 1.4.9>

## Icons (app/src/main/java/com/saulhdev/feeder/ui/icons/phosphor)

Phosphor Icons are MIT-licensed (see ATTRIBUTION.md). The source column
compares each drawing number for number with Phosphor's, in every weight.

### Phosphor.Archive
- File: `Archive.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BackupPage.kt:363`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SettingsSection.kt:81`

### Phosphor.ArrowCounterClockwise
- File: `ArrowCounterClockwise.kt`
- Source: unchecked
- Used in (7):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:938`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BackupPage.kt:401`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SuggestionsPage.kt:121`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/LearnedPage.kt:182`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BrokenFeedsPage.kt:301`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:659`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:771`

### Phosphor.ArrowLeft
- File: `ArrowLeft.kt`
- Source: unchecked
- Used in (5):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/FeedSearchBar.kt:100`
  - `app/src/main/java/com/saulhdev/feeder/ui/components/SourceFilterBar.kt:84`
  - `app/src/main/java/com/saulhdev/feeder/ui/components/ViewWithActionBar.kt:111`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:432`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/LearnedPage.kt:105`

### Phosphor.ArrowSquareOut
- File: `ArrowSquareOut.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/PictureViewer.kt:251`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt:473`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticlePage.kt:251`

### Phosphor.ArrowUUpLeft
- File: `ArrowUUpLeft.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt:142`

### Phosphor.ArrowsClockwise
- File: `ArrowsClockwise.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SettingsSection.kt:80`

### Phosphor.ArrowsDownUp
- File: `ArrowsDownUp.kt`
- Source: Phosphor (says so)
- Used in (4):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:480`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt:208`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1301`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1310`

### Phosphor.Article
- File: `Article.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt:470`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt:243`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:239`

### Phosphor.Asterisk
- File: `Asterisk.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1149`

### Phosphor.BookBookmark
- File: `BookBookmark.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:556`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:693`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:856`

### Phosphor.BookOpenUser
- File: `BookOpenUser.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SettingsSection.kt:79`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:272`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:557`

### Phosphor.Bookmarks
- File: `Bookmarks.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:553`

### Phosphor.BracketsSquare
- File: `BracketsSquare.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:928`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:736`

### Phosphor.Browser
- File: `Browser.kt`
- Source: unchecked
- Used in (6):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt:471`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceAddPage.kt:410`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BrokenFeedsPage.kt:232`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BrokenFeedsPage.kt:319`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:482`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:345`

### Phosphor.Bug
- File: `Bug.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SettingsSection.kt:83`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1024`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1057`

### Phosphor.CaretDown
- File: `CaretDown.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/Block.kt:131`

### Phosphor.CaretUp
- File: `CaretUp.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/FeedScaffold.kt:709`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticleListPage.kt:608`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1328`

### Phosphor.ChatCircle
- File: `ChatCircle.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticlePage.kt:443`

### Phosphor.Check
- File: `Check.kt`
- Source: unchecked
- Used in (15):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/CategoryChipRow.kt:142`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:490`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:504`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:900`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:1004`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt:190`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AccountPage.kt:301`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AccountPage.kt:396`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceAddPage.kt:497`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceAddPage.kt:621`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceAddPage.kt:658`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BrokenFeedsPage.kt:265`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt:162`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/InsecureFeedsPage.kt:136`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/InsecureFeedsPage.kt:218`

### Phosphor.CheckCircle
- File: `CheckCircle.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/Chip.kt:111`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceAddPage.kt:596`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt:407`

### Phosphor.Circle
- File: `Circle.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/Chip.kt:112`

### Phosphor.CircleHalf
- File: `CircleHalf.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:324`

### Phosphor.Clock
- File: `Clock.kt`
- Source: unchecked
- Used in (5):
  - `app/src/main/java/com/saulhdev/feeder/viewmodels/SourceListViewModel.kt:671`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:253`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:316`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:902`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:911`

### Phosphor.CloudArrowDown
- File: `CloudArrowDown.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AccountPage.kt:194`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:374`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:393`

### Phosphor.CloudArrowUp
- File: `CloudArrowUp.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:514`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:531`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:540`

### Phosphor.CloudSun
- File: `CloudSun.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:297`

### Phosphor.Copy
- File: `Copy.kt`
- Source: Phosphor (says so)
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:528`

### Phosphor.Copyleft
- File: `Copyleft.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/navigation/PageItem.kt:36`

### Phosphor.DotsThreeVertical
- File: `DotsThreeVertical.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/OverflowMenu.kt:76`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:133`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:511`

### Phosphor.DownloadSimple
- File: `DownloadSimple.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/PictureViewer.kt:229`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BackupPage.kt:415`

### Phosphor.EnvelopeSimple
- File: `EnvelopeSimple.kt`
- Source: Phosphor (says so)
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:404`

### Phosphor.EyeSlash
- File: `EyeSlash.kt`
- Source: Phosphor (says so)
- Used in (8):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:166`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/LearnedPage.kt:285`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/LearnedPage.kt:332`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:472`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:476`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:816`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:830`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1163`

### Phosphor.FileArrowDown
- File: `FileArrowDown.kt`
- Source: Phosphor (says so)
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:547`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BookmarkImportPage.kt:132`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:714`

### Phosphor.FileArrowUp
- File: `FileArrowUp.kt`
- Source: Phosphor (says so)
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:550`

### Phosphor.Folder
- File: `Folder.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BackupPage.kt:352`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:493`

### Phosphor.FunnelSimple
- File: `FunnelSimple.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:847`

### Phosphor.GearSix
- File: `GearSix.kt`
- Source: unchecked
- Used in (6):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/BreakingAlertsPreference.kt:104`
  - `app/src/main/java/com/saulhdev/feeder/ui/components/BackgroundDataHint.kt:85`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/FeedScaffold.kt:377`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/LauncherPage.kt:142`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt:469`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticleListPage.kt:576`

### Phosphor.GithubLogo
- File: `GithubLogo.kt`
- Source: unchecked
- Used in (5):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:410`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:461`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1226`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1235`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1243`

### Phosphor.Graph
- File: `Graph.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:531`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:649`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:683`

### Phosphor.Hash
- File: `Hash.kt`
- Source: unchecked
- Used in (9):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:517`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:889`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:906`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:911`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt:296`
  - `app/src/main/java/com/saulhdev/feeder/viewmodels/SourceListViewModel.kt:634`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:950`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1096`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1141`

### Phosphor.HeartStraight
- File: `HeartStraight.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:300`

### Phosphor.Info
- File: `Info.kt`
- Source: unchecked
- Used in (15):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:157`
  - `app/src/main/java/com/saulhdev/feeder/ui/navigation/NavigationManager.kt:196`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BackupPage.kt:290`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/LauncherPage.kt:178`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceAddPage.kt:497`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:477`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:593`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:601`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:617`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:632`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:961`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1104`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1273`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1281`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1318`

### Phosphor.Lifebuoy
- File: `Lifebuoy.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SettingsSection.kt:82`

### Phosphor.LinkBreak
- File: `LinkBreak.kt`
- Source: Phosphor (says so)
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:534`

### Phosphor.ListChecks
- File: `ListChecks.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:788`

### Phosphor.ListDashes
- File: `ListDashes.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/navigation/PageItem.kt:41`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:933`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:212`

### Phosphor.LockSimpleOpen
- File: `LockSimpleOpen.kt`
- Source: Phosphor (says so)
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:537`

### Phosphor.MagnifyingGlass
- File: `MagnifyingGlass.kt`
- Source: Phosphor (says so)
- Used in (6):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/FeedScaffold.kt:347`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt:328`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticleListPage.kt:536`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BookmarkImportPage.kt:160`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/InsecureFeedsPage.kt:123`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/InsecureFeedsPage.kt:246`

### Phosphor.MapPin
- File: `MapPin.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:306`

### Phosphor.Megaphone
- File: `Megaphone.kt`
- Source: unchecked
- Used in (7):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleCard.kt:1089`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:427`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:449`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:458`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:991`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1000`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:1069`

### Phosphor.Moon
- File: `Moon.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:173`

### Phosphor.Newspaper
- File: `Newspaper.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SettingsSection.kt:78`

### Phosphor.PaintRoller
- File: `PaintRoller.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SettingsSection.kt:76`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:153`

### Phosphor.PencilSimple
- File: `PencilSimple.kt`
- Source: Phosphor (says so)
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/CategoryListPage.kt:137`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BrokenFeedsPage.kt:329`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:419`

### Phosphor.Play
- File: `Play.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:746`
  - `app/src/main/java/com/saulhdev/feeder/utils/HtmlToComposable.kt:1815`

### Phosphor.Plus
- File: `Plus.kt`
- Source: unchecked
- Used in (7):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:458`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SuggestionsPage.kt:187`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/FeedLibraryPage.kt:159`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt:540`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BlockedWordsPage.kt:136`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BookmarkImportPage.kt:227`
  - `app/src/main/java/com/saulhdev/feeder/viewmodels/SourceListViewModel.kt:652`

### Phosphor.Power
- File: `Power.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:917`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AccountPage.kt:203`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:894`

### Phosphor.Prohibit
- File: `Prohibit.kt`
- Source: Phosphor (says so)
- Used in (7):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:156`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:163`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:922`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BackupPage.kt:383`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SuggestionsPage.kt:193`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:703`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:930`

### Phosphor.PushPin
- File: `PushPin.kt`
- Source: Phosphor (says so)
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/SourceItem.kt:221`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleCard.kt:1052`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:152`

### Phosphor.Rss
- File: `Rss.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt:268`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SettingsSection.kt:77`

### Phosphor.ShareNetwork
- File: `ShareNetwork.kt`
- Source: unchecked
- Used in (3):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/PictureViewer.kt:242`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:151`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticlePage.kt:271`

### Phosphor.SlidersHorizontal
- File: `SlidersHorizontal.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/FeedScaffold.kt:356`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticleListPage.kt:544`

### Phosphor.SlidersHorizontalFill
- File: `SlidersHorizontalFill.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/FeedScaffold.kt:356`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticleListPage.kt:543`

### Phosphor.SortAscending
- File: `SortAscending.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:502`

### Phosphor.SortDescending
- File: `SortDescending.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:502`

### Phosphor.Sparkle
- File: `Sparkle.kt`
- Source: Phosphor (says so)
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:155`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:724`

### Phosphor.SpeakerHigh
- File: `SpeakerHigh.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:839`

### Phosphor.Stack
- File: `Stack.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:920`

### Phosphor.Swatches
- File: `Swatches.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:189`

### Phosphor.TextAa
- File: `TextAa.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/viewmodels/SourceListViewModel.kt:629`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:202`

### Phosphor.ThumbsDown
- File: `ThumbsDown.kt`
- Source: unchecked
- Used in (4):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/NotInterestedSwipe.kt:144`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:165`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt:341`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:941`

### Phosphor.TrashSimple
- File: `TrashSimple.kt`
- Source: unchecked
- Used in (7):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:893`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt:182`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/LearnedPage.kt:292`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BlockedWordsPage.kt:181`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/CategoryListPage.kt:140`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BrokenFeedsPage.kt:340`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:674`

### Phosphor.UploadSimple
- File: `UploadSimple.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/BackupPage.kt:424`

### Phosphor.UserCircle
- File: `UserCircle.kt`
- Source: unchecked
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:548`

### Phosphor.WifiHigh
- File: `WifiHigh.kt`
- Source: unchecked
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/SourceItem.kt:164`
  - `app/src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt:865`

### Phosphor.X
- File: `X.kt`
- Source: unchecked
- Used in (8):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/PictureViewer.kt:219`
  - `app/src/main/java/com/saulhdev/feeder/ui/components/FeedSearchBar.kt:133`
  - `app/src/main/java/com/saulhdev/feeder/ui/components/WhatsNewCard.kt:260`
  - `app/src/main/java/com/saulhdev/feeder/ui/components/SourceFilterBar.kt:111`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ActiveFilters.kt:157`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:432`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SourceListPage.kt:613`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/LearnedPage.kt:105`

## Images (app/src/main/res)

Whisper's own artwork (brand marks, weather and Glance icons) unless the
name says otherwise. Each density folder holds a copy of the same image.

### drawable/empty_bookmarks_dark
- Files: `drawable-nodpi/empty_bookmarks_dark.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/BookmarksEmptyState.kt:61`

### drawable/empty_bookmarks_light
- Files: `drawable-nodpi/empty_bookmarks_light.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/BookmarksEmptyState.kt:62`

### drawable/empty_feed_dark
- Files: `drawable-nodpi/empty_feed_dark.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/FeedEmptyState.kt:102`

### drawable/empty_feed_light
- Files: `drawable-nodpi/empty_feed_light.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/FeedEmptyState.kt:102`

### drawable/ic_brand_mark
- Files: `drawable-hdpi/ic_brand_mark.png`, `drawable-mdpi/ic_brand_mark.png`, `drawable-xhdpi/ic_brand_mark.png`, `drawable-xxhdpi/ic_brand_mark.png`, `drawable-xxxhdpi/ic_brand_mark.png`
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/BrandTitle.kt:62`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SplashPage.kt:155`

### drawable/ic_glance_articles_read
- Files: `drawable-hdpi/ic_glance_articles_read.png`, `drawable-mdpi/ic_glance_articles_read.png`, `drawable-xhdpi/ic_glance_articles_read.png`, `drawable-xxhdpi/ic_glance_articles_read.png`, `drawable-xxxhdpi/ic_glance_articles_read.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/GlanceRow.kt:259`

### drawable/ic_glance_location
- Files: `drawable-hdpi/ic_glance_location.png`, `drawable-mdpi/ic_glance_location.png`, `drawable-xhdpi/ic_glance_location.png`, `drawable-xxhdpi/ic_glance_location.png`, `drawable-xxxhdpi/ic_glance_location.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/GlanceRow.kt:247`

### drawable/ic_glance_sunrise
- Files: `drawable-hdpi/ic_glance_sunrise.png`, `drawable-mdpi/ic_glance_sunrise.png`, `drawable-xhdpi/ic_glance_sunrise.png`, `drawable-xxhdpi/ic_glance_sunrise.png`, `drawable-xxxhdpi/ic_glance_sunrise.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/GlanceRow.kt:235`

### drawable/ic_glance_sunset
- Files: `drawable-hdpi/ic_glance_sunset.png`, `drawable-mdpi/ic_glance_sunset.png`, `drawable-xhdpi/ic_glance_sunset.png`, `drawable-xxhdpi/ic_glance_sunset.png`, `drawable-xxxhdpi/ic_glance_sunset.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/GlanceRow.kt:234`

### drawable/ic_glance_weather_clear
- Files: `drawable-hdpi/ic_glance_weather_clear.png`, `drawable-mdpi/ic_glance_weather_clear.png`, `drawable-xhdpi/ic_glance_weather_clear.png`, `drawable-xxhdpi/ic_glance_weather_clear.png`, `drawable-xxxhdpi/ic_glance_weather_clear.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:229`

### drawable/ic_glance_weather_clear_night
- Files: `drawable-hdpi/ic_glance_weather_clear_night.png`, `drawable-mdpi/ic_glance_weather_clear_night.png`, `drawable-xhdpi/ic_glance_weather_clear_night.png`, `drawable-xxhdpi/ic_glance_weather_clear_night.png`, `drawable-xxxhdpi/ic_glance_weather_clear_night.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:230`

### drawable/ic_glance_weather_cloudy
- Files: `drawable-hdpi/ic_glance_weather_cloudy.png`, `drawable-mdpi/ic_glance_weather_cloudy.png`, `drawable-xhdpi/ic_glance_weather_cloudy.png`, `drawable-xxhdpi/ic_glance_weather_cloudy.png`, `drawable-xxxhdpi/ic_glance_weather_cloudy.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:233`

### drawable/ic_glance_weather_fog
- Files: `drawable-hdpi/ic_glance_weather_fog.png`, `drawable-mdpi/ic_glance_weather_fog.png`, `drawable-xhdpi/ic_glance_weather_fog.png`, `drawable-xxhdpi/ic_glance_weather_fog.png`, `drawable-xxxhdpi/ic_glance_weather_fog.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:234`

### drawable/ic_glance_weather_partly_cloudy
- Files: `drawable-hdpi/ic_glance_weather_partly_cloudy.png`, `drawable-mdpi/ic_glance_weather_partly_cloudy.png`, `drawable-xhdpi/ic_glance_weather_partly_cloudy.png`, `drawable-xxhdpi/ic_glance_weather_partly_cloudy.png`, `drawable-xxxhdpi/ic_glance_weather_partly_cloudy.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:231`

### drawable/ic_glance_weather_partly_cloudy_night
- Files: `drawable-hdpi/ic_glance_weather_partly_cloudy_night.png`, `drawable-mdpi/ic_glance_weather_partly_cloudy_night.png`, `drawable-xhdpi/ic_glance_weather_partly_cloudy_night.png`, `drawable-xxhdpi/ic_glance_weather_partly_cloudy_night.png`, `drawable-xxxhdpi/ic_glance_weather_partly_cloudy_night.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:232`

### drawable/ic_glance_weather_rain
- Files: `drawable-hdpi/ic_glance_weather_rain.png`, `drawable-mdpi/ic_glance_weather_rain.png`, `drawable-xhdpi/ic_glance_weather_rain.png`, `drawable-xxhdpi/ic_glance_weather_rain.png`, `drawable-xxxhdpi/ic_glance_weather_rain.png`
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/GlanceRow.kt:402`
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:245`

### drawable/ic_glance_weather_rain_night
- Files: `drawable-hdpi/ic_glance_weather_rain_night.png`, `drawable-mdpi/ic_glance_weather_rain_night.png`, `drawable-xhdpi/ic_glance_weather_rain_night.png`, `drawable-xxhdpi/ic_glance_weather_rain_night.png`, `drawable-xxxhdpi/ic_glance_weather_rain_night.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:245`

### drawable/ic_glance_weather_snow
- Files: `drawable-hdpi/ic_glance_weather_snow.png`, `drawable-mdpi/ic_glance_weather_snow.png`, `drawable-xhdpi/ic_glance_weather_snow.png`, `drawable-xxhdpi/ic_glance_weather_snow.png`, `drawable-xxxhdpi/ic_glance_weather_snow.png`
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:237`
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:239`

### drawable/ic_glance_weather_storm
- Files: `drawable-hdpi/ic_glance_weather_storm.png`, `drawable-mdpi/ic_glance_weather_storm.png`, `drawable-xhdpi/ic_glance_weather_storm.png`, `drawable-xxhdpi/ic_glance_weather_storm.png`, `drawable-xxxhdpi/ic_glance_weather_storm.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:240`

### drawable/ic_glance_weather_unknown
- Files: `drawable-hdpi/ic_glance_weather_unknown.png`, `drawable-mdpi/ic_glance_weather_unknown.png`, `drawable-xhdpi/ic_glance_weather_unknown.png`, `drawable-xxhdpi/ic_glance_weather_unknown.png`, `drawable-xxxhdpi/ic_glance_weather_unknown.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/manager/glance/WeatherRepository.kt:241`

### drawable/ic_notification
- Files: `drawable-hdpi/ic_notification.png`, `drawable-mdpi/ic_notification.png`, `drawable-xhdpi/ic_notification.png`, `drawable-xxhdpi/ic_notification.png`, `drawable-xxxhdpi/ic_notification.png`
- Used in (4):
  - `app/src/main/java/com/saulhdev/feeder/manager/update/UpdateCheckWorker.kt:203`
  - `app/src/main/java/com/saulhdev/feeder/manager/sync/BreakingAlert.kt:143`
  - `app/src/main/java/com/saulhdev/feeder/manager/sync/SyncWatchdog.kt:290`
  - `app/src/main/java/com/saulhdev/feeder/manager/sync/FeedSyncer.kt:414`

### drawable/ic_splash_mark
- Files: `drawable-hdpi/ic_splash_mark.png`, `drawable-mdpi/ic_splash_mark.png`, `drawable-xhdpi/ic_splash_mark.png`, `drawable-xxhdpi/ic_splash_mark.png`, `drawable-xxxhdpi/ic_splash_mark.png`
- Used in (1):
  - `app/src/main/res/values/styles.xml:63`

### drawable/ic_whisper_save
- Files: `drawable/ic_whisper_save.xml`
- Used in (5):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/SaveMark.kt:78`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/FeedScaffold.kt:362`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleCard.kt:730`
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleMenu.kt:149`
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/ArticleListPage.kt:562`

### drawable/ic_wordmark_light
- Files: `drawable-hdpi/ic_wordmark_light.png`, `drawable-mdpi/ic_wordmark_light.png`, `drawable-xhdpi/ic_wordmark_light.png`, `drawable-xxhdpi/ic_wordmark_light.png`, `drawable-xxxhdpi/ic_wordmark_light.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SplashPage.kt:165`

### drawable/ic_wordmark_navy
- Files: `drawable-hdpi/ic_wordmark_navy.png`, `drawable-mdpi/ic_wordmark_navy.png`, `drawable-xhdpi/ic_wordmark_navy.png`, `drawable-xxhdpi/ic_wordmark_navy.png`, `drawable-xxxhdpi/ic_wordmark_navy.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/SplashPage.kt:166`

### drawable/ic_youtube
- Files: `drawable/ic_youtube.xml`
- Used in (5):
  - `app/src/main/java/com/saulhdev/feeder/utils/HtmlToComposable.kt:1729`
  - `app/src/main/java/com/saulhdev/feeder/utils/HtmlToComposable.kt:1730`
  - `app/src/main/java/com/saulhdev/feeder/utils/HtmlToComposable.kt:1791`
  - `app/src/main/java/com/saulhdev/feeder/utils/HtmlToComposable.kt:1792`
  - `app/src/main/java/com/saulhdev/feeder/utils/HtmlToComposable.kt:1793`

### drawable/lockup_horizontal_notag_dark
- Files: `drawable-nodpi/lockup_horizontal_notag_dark.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/OnboardingPage.kt:194`

### drawable/lockup_horizontal_notag_light
- Files: `drawable-nodpi/lockup_horizontal_notag_light.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/OnboardingPage.kt:195`

### drawable/nyancat_labs_symbol
- Files: `drawable-nodpi/nyancat_labs_symbol.webp`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:521`

### drawable/onboarding_bg_dark
- Files: `drawable-nodpi/onboarding_bg_dark.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/OnboardingPage.kt:156`

### drawable/onboarding_bg_light
- Files: `drawable-nodpi/onboarding_bg_light.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/OnboardingPage.kt:156`

### drawable/placeholder_article_dark
- Files: `drawable-nodpi/placeholder_article_dark.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleCard.kt:997`

### drawable/placeholder_article_light
- Files: `drawable-nodpi/placeholder_article_light.png`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/ui/overlay/ArticleCard.kt:998`

### drawable/placeholder_image_article_day
- Files: `drawable/placeholder_image_article_day.xml`
- Used in (1):
  - `app/src/main/java/com/saulhdev/feeder/utils/HtmlToComposable.kt:1948`

### mipmap/ic_launcher
- Files: `mipmap-anydpi/ic_launcher.xml`
- Used in (2):
  - `app/src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt:138`
  - `app/src/main/AndroidManifest.xml:108`

### mipmap/ic_launcher_foreground
- Files: `mipmap-hdpi/ic_launcher_foreground.png`, `mipmap-mdpi/ic_launcher_foreground.png`, `mipmap-xhdpi/ic_launcher_foreground.png`, `mipmap-xxhdpi/ic_launcher_foreground.png`, `mipmap-xxxhdpi/ic_launcher_foreground.png`
- Used in (4):
  - `app/src/main/java/com/saulhdev/feeder/ui/components/WhatsNewCard.kt:240`
  - `app/src/main/java/com/saulhdev/feeder/ui/components/WhatsNewCard.kt:276`
  - `app/src/main/res/mipmap-anydpi/ic_launcher_round.xml:4`
  - `app/src/main/res/mipmap-anydpi/ic_launcher.xml:4`

### mipmap/ic_launcher_monochrome
- Files: `mipmap-hdpi/ic_launcher_monochrome.png`, `mipmap-mdpi/ic_launcher_monochrome.png`, `mipmap-xhdpi/ic_launcher_monochrome.png`, `mipmap-xxhdpi/ic_launcher_monochrome.png`, `mipmap-xxxhdpi/ic_launcher_monochrome.png`
- Used in (2):
  - `app/src/main/res/mipmap-anydpi/ic_launcher_round.xml:5`
  - `app/src/main/res/mipmap-anydpi/ic_launcher.xml:5`

### mipmap/ic_launcher_round
- Files: `mipmap-anydpi/ic_launcher_round.xml`
- Used in (1):
  - `app/src/main/AndroidManifest.xml:110`
