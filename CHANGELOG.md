# Changelog

All notable changes to Karvo are listed here. Versions 1.0–1.3 were released as **MasterSki**.

## [4.3.3] — 2026-12-31

### Fixed
- **Overview**: the minutes of the total show small at the bottom right of the hours, and no longer disappear on narrow screens from 100 hours.
- **Lessons**: the lessons of one day can no longer add up to more than 24 hours, also when added from a linked PC.
- Minor fixes.

## [4.3.2] — 2026-12-28

### Added
- When Karvo **answers a report** you sent, a card on Lessons says so, with a button to read the answer.
- **Athletes**: in Setup, tap a section's name to rename it for all its athletes; the name of another section joins the two (#18).

### Fixed
- **New lessons**: a lesson not saved yet stays on the day it was added to, instead of showing on every day picked; Save stores those of every day (#17).
- **Athletes**: putting athletes of different sections in a section no longer starts from "No section", which took them all out of theirs if saved as it was.

## [4.3.1] — 2026-12-27

### Added
- **Rate Karvo** (Google Play version): a card in Settings opens Karvo's page on Google Play; Karvo also asks from the 20th lesson, and "Later" asks again after 20 more.

## [4.3] — 2026-12-26

### Added
- **Share Karvo**: a card at the top of Settings sends a message with karvo.rxsas.it; Karvo also asks once, after the 10th lesson.

## [4.2] — 2026-12-22

### Added
- Announcements can show **new drawings of Kevin**, downloaded with the news, without updating Karvo.
- At **Christmas** (8 December to 6 January) Kevin wears a Christmas hat.

### Changed
- A student's name typed or pasted **in capitals** is written normally, already in the field: "ROSSI MARIO" becomes "Rossi Mario" (#16).

## [4.1] — 2026-12-20

### Added
- **New lessons**: + opens a whole day on one page. Pick the day, see the lessons already there, and add as many as you like one question at a time; hold a lesson to move it, slide it right to delete it, then save them all at once.
- **News from Karvo** in Settings: every current announcement, also the ones you closed, to read again.
- Big announcements can have **several pages to swipe through**, and an announcement's button can open a place in Karvo (a new lesson, Athletes, Overview, Settings, Backups).

### Changed
- Announcements on Lessons show **one card at a time** ("1 of 2"): closing it brings the next.
- **Updates from Google Play**: Karvo looks for a new version every time it's opened, not only when it starts from scratch. "No thanks" keeps the same version from asking again until the next day.

## [4.0.2] — 2026-12-17

### Changed
- **News from Karvo** is looked for every time Karvo is opened, not only once a day at 07:30, so news published during the day shows the same day.

## [4.0.1] — 2026-12-17

### Changed
- Athletes **Statistics**: the attendance grid counts each athlete's sessions **per month** (light numbers over a thin line that fills with their share of that month's sessions, gold when they were at all of them), with the total at the end and the most present first.
- Everyone updating starts on **Alpine Glass** once; another theme can still be picked in Settings and is kept from then on.

## [4.0] — 2026-12-14

### Added
- **Alpine Glass**, the new default look: Alpine Night with frosted glass tiles that blur the sky and the mountains behind them. Lessons lie open on the sky as a **trail** down each month, a dot per lesson in its rate's color; Overview's months are a trail too, blue where paid and gold where something is still owed. A saved theme choice is kept, and Alpine Night and Classic are still in Settings.
- **Athletes**, for instructors who also coach a team: switch it on in *Settings* and an *Athletes* tab appears between Lessons and Overview, with Kevin and a quick tour of its own.
  - **Setup**: athletes with name, birth year, notes and a section (hold athletes to put them in one), and your disciplines (10 to start with, renamed or deleted as you like).
  - **Sessions**: date, place, discipline, attendance (folded by section) and notes. Sessions after today are *Planned*; a session counts once confirmed, and at 20:00 Karvo reminds you about today's one if it isn't. Hold sessions to change or delete several, swipe one left to right to delete it.
  - **Videos** of each athlete at a session, from Karvo's camera (no time limit, zoom by swiping up and down), saved in *Movies/Karvo Athletes/<name>*. Karvo's player slows down to a tenth (drag down) and steps frame by frame (drag sideways).
  - **Statistics**: sessions, athletes and average attendance, disciplines as a donut, and an attendance grid; every athlete has their own page with attendance, disciplines, videos and race results.
  - **Races**: results read from the organisers' **PDF** or from **photos** of the sheet (gallery, or Karvo's sheet camera page by page, read on the phone), with your athletes in gold, placings per birth year with cup points, and **circuit standings**. The original stays with the race to look at again. Tap anyone in the standings for their page: races, points, points among their birth year, best placing, podiums and wins on that circuit, and their lifetime stats (∞). On Races the gold button is a flag, and a Home button next to Back returns to the races list.
  - Athletes, sessions and races ride along in backups and in CSV export and import.
- **News from Karvo**: every morning at 07:30 Karvo looks for announcements on karvo.rxsas.it and shows them as a card on Lessons with Kevin (closed for good with ✕), as a page once at start for the important ones, and as a notification when marked so. Nothing about you is sent.
- Lessons, sessions and races **open as a summary**: big title and date, figure tiles, facts and notes; the pencil makes them editable.

### Changed
- The keyboard no longer pushes the page up: forms end at the keyboard and *Save* stays reachable.
- Deleting selected lessons slides them off one after the other.
- Smoother page changes and a panoramic mountain backdrop that scrolls with the pages; the tab bar has no pill behind the selected tab.
- The GitHub APK is built for phones only (no x86 copies).

## [3.10] — 2026-12-09

### Added
- **Your own hour shortcuts** on the new lesson page: **+** at the end adds one (hours and minutes, up to 24 h, at most 5), and they stay in the order you set.
- **Hold a shortcut** to lift it: a *Delete* bubble appears above it (it goes after a few seconds or a tap elsewhere), or **drag it** along the row to move it; the others glide aside and the + steps out of the way.

### Changed
- **Changing language** reloads Karvo behind the splash screen instead of showing a black screen.

## [3.9] — 2026-12-02

### Added
- **Select lessons**: hold a lesson to select it (it sinks a little, then a checkbox slides in on every lesson), tap others to add them. The header then **deletes** them, after asking, or **moves them to another rate**; the rate list ticks the one they are on. While selecting, every lesson shows its rate's dot.
- **Season picker on Lessons**, like Overview's: Lessons opens on this season, and the two pickers share the choice. *All time* separates the seasons with a divider. Changing season fades the page out and springs the new one in.
- The **quick tour** shows example lessons when there are none yet, so Lessons and Overview look as they will (never saved, gone when the tour ends).

### Changed
- **Swipe a lesson left to right to delete it**; right to left now switches page, as everywhere else.
- Swiping between pages from Lessons follows the finger at once.
- **Search**: the list stops under the search field and filters and fades out there; a new search or filter starts from the top.
- The quick tour's *Report a problem* step says Karvo is made by one person, so reports are welcome.

## [3.8] — 2026-11-25

### Added
- **Several hourly rates** (*Settings → Hourly rates*): each has a name, an amount and a color. The first one is the default; the ⋮ menu makes another rate the default, edits it or deletes it. Two rates can't share a name.
- When adding or editing a lesson, colored **rate chips** pick its rate (the default is preselected). Lessons not on the default rate show a small colored dot in every list.
- Totals, months, seasons, students and what's still unpaid count **each lesson at its own rate**.
- CSV export and backups gain a `rate` column (the rate's name), so a restore keeps each lesson's rate. Older files still import, on the default rate.
- The PC link sends the rates, so karvo.rxsas.it shows and edits them too.

### Changed
- The old single hourly rate becomes a default rate called **Standard**.
- Changing the default rate keeps what older lessons earn; deleting a rate moves its lessons to the default.
- **Smoother quick tour**: the highlight waits for each page to settle instead of wandering over it, the card stays on screen and only its text changes, and the ring pulses softly. The highlighted button also clears the screen title.

## [3.7] — 2026-11-17

### Added
- **Search**: the magnifier next to the *Lessons* title finds lessons by student or note, and the **Not paid** / **Paid** chips filter the list.
- **Report a problem** (*Settings*): its own page to send a title and a description. It becomes a public issue on github.com/RexSAS/Karvo (no lessons are sent), with *Send by email instead* as a fallback. **My reports** lists the reports sent from this phone with Open/Closed and the answers, and you can **reply** to your open ones. If too many reports are sent, Karvo says to try again in an hour.
- The **quick tour** now also covers search, the season picker, badges, the top students and Report a problem, and mentions the widget's +.

### Changed
- **Animated badges** on Overview and the badge page: a shine passes over them every few seconds, they float gently, the ice badges' rays turn, and from amethyst up they twinkle.
- The quick tour scrolls each highlighted button well clear of the tab bar; the highlight follows it smoothly and the card glides between the top and the bottom of the screen.

## [3.6.1] — 2026-11-17

### Changed
- Badge names: the 5h badge is now **First snow** (Prima neve), the 400h one **Freerider** and the 500h one **Snow king** (Re delle nevi). **Red run** now comes at 50h and **Parallel** at 75h.

## [3.6] — 2026-11-16

### Added
- **Season badges**: 14 badges unlock with the hours of the current season, from **Karver** (1h) through First tracks, Bunny hill, Snowplough, Parallel, Red run, Edge master, Black run, Mogul master, Off-piste, Powder hound, Avalanche and Summit to **Legend of the slopes** (600h). They come as rank emblems in five metals (bronze, silver, gold, amethyst, ice), with chevrons for the step inside a metal; wings, a crown and light rays mark the higher ones.
- On Overview the season's badge sits to the right of the hours (a dashed outline before the first). Tapping it opens the **Badges** page: the badge big, a progress bar to the next one, every badge, and the best badge of each season.
- **Unlocking a badge** posts a notification (its own "Badges" channel) and plays an unlock moment in the app: light rays, the badge popping in with sparkles, then its name. Lessons from the PC link count too.
- **Home-screen widgets**: **This week** and **This month** (2×2: hours, lessons, and a + for a new lesson), **Overview** (4×2: the week big, month, today and season small, and the next event) and **This week vs last** (4×2: hours per day of both weeks as curves, and the difference so far).

### Changed
- The app stays in portrait.

## [3.5] — 2026-11-13

### Added
- **Season picker on Overview**: Overview now opens on this season. The pill next to the title switches to any past season or to **Lifetime**; every number, chart and list on the page follows it ("To be paid" always counts everything).
- **Student page**: tap a student on the podium (or in 4th and 5th place) for their total hours, lessons, average lesson, first and last lesson, earnings behind the eye, their last 6 months, this season against the last, and all their lessons by month.
- **Swipe right to go back** on the inner pages (month, student, lesson, backups, restore, linked PCs). The day page, the photo viewer and the calendar keep their own sideways swipes.
- **Season start**: at 07:30 on the season's first day, Kevin says "Season is starting! Enjoy the slopes!". The first time Karvo opens in a new season, a welcome card sums up last season (hours, lessons, students) and says how many of its months are still to be paid.

### Changed
- Lists scroll on softly under the headers and the tab bar instead of stopping at a straight line.
- The lessons on the month and student pages sit in rounded cards, as on Lessons.
- The student suggestions close when the keyboard goes away.

### Fixed
- The logo had a thin blue sliver outside the summit, on the right; it is gone everywhere (app icon, splash, Play icon, karvo.rxsas.it).

## [3.4] — 2026-11-13

### Added
- **Photobomb**, a new way to share a moment, and the first one in the share picker: your photo fills an Instagram-story-sized picture, Kevin pops up in the bottom-right corner with your photo reflected in his goggles, and **KARVO** with the day sits bottom-left in navy with a white border. Share it as a story or to any app, like Frame and Banner.

## [3.3.1] — 2026-11-12

### Fixed
- On smaller phones the Overview tiles cut the average lesson to the hours ("1h" instead of "1h 42m"). The numbers now shrink to fit.

## [3.3] — 2026-11-11

### Changed
- **A new look, "First Light"**: the night sky at sunrise over three mountain ranges, glass cards, a floating tab bar, a gold add button, and the season's hours as a large number on a gold horizon line. The Classic theme keeps its colours with the same shapes.
- **A new logo and app icon**: the carved peak, a summit split by one ski carve, with the sun. The icon also has a themed (one-colour) version for Android 13 and later.
- **A new opening**: the first light runs down the peak and the sun rises.
- **Jost** for titles and large numbers (a free font, included in the app).
- **Kevin, the Karvo penguin**, says hello on the first start and sleeps in the snow on empty pages.
- The last 6 months are drawn as a mountain ridge; Settings are grouped in cards.
- Share images use the new logo and font.

### PC and iPhone
- The same new look, logo, opening and Kevin on karvo.rxsas.it.

## [3.2.1] — 2026-11-10

### Changed
- **Seasons start in December by default** (was November), on the phone and on karvo.rxsas.it. If you already picked a month in Settings, it stays as it is.
- The welcome screen shows the animated Karvo logo, and the quick tour glides between the things it points at.
- Play Store installs offer the update when a newer Karvo is on Play, download it in the background and ask to restart.

### PC
- On the calendar, click the **Unpaid** badge to mark that month as paid.

## [3.2] — 2026-11-08

### Added
- **Events**: the calendar icon at the top of *Lessons* opens your **Calendar**; tap any day (even an empty or future one) to add events to it, as many as you like, like "Ski school meeting 17:00". On that day Karvo reminds you at **07:30**; allow *Alarms & reminders* so it rings exactly on time. If the phone was off at 07:30, the reminder shows when it's back on.
- **Coming up**: the *Lessons* page shows the events of today and the next 3 days (Today, Tomorrow, In 2 days, In 3 days).
- **Events on your PC**: linked PCs show your events on the calendar and can add, edit and delete them; the phone stays the master copy.
- Backups made inside the app now keep your events too, and restoring a backup brings them back.
- **Welcome and quick tour**: the first time you open Karvo it welcomes you and offers a 30-second tour of the main things (adding lessons, the calendar and moments, settings, backups, linking a PC). See it again any time from *Settings → Show the quick tour*.
- **What's new**: after an update, Karvo shows once what changed.

## [3.1] — 2026-11-08

### Added
- **Use Karvo on your PC**: open **karvo.rxsas.it** on your computer and link it to your phone in *Settings → Linked PCs → Link a PC* by scanning the code on screen. While Karvo is open on your phone, the PC shows your lessons, calendar, totals and statistics on a big screen, and every change you make there (new lessons, edits, paid months, your rate) is saved on your phone. Your phone stays the master copy.
- **Stays connected**: once a PC is connected, a notification keeps the link alive when you lock the phone or switch apps; tap **Disconnect** to end it. It also ends after 30 minutes without changes.
- **Private by design**: phone and PC talk end-to-end encrypted, with a key exchanged only through the QR code. Linking asks for your fingerprint or face if Karvo uses it to show earnings. The PC keeps a read-only copy while the phone is away, and can restore it to an empty phone.

## [3.0] — 2026-10-27

### Added
- **Moments**: tap the new camera button on *Lessons* to capture your day on the slopes: tap the shutter for a photo, or hold it for a video of up to 10 seconds. Each day keeps up to 3 moments; when the day is full, you pick the one to replace. Moments are saved to a **Karvo** album in your gallery. Every photo gets Karvo's look: lifted shadows, a soft roll-off on bright snow and sky, and richer colours that leave skin natural. On phones that share their own camera processing with apps, a button turns it on: **HDR** (on by default) or, where only that is offered, **Night** (off by default, for dusk and evening).
- **Moments calendar and daily recap**: the *Moments* page is a calendar where each day shows its moment, and days with lessons get a dot. Tap a day to see its moments, its lessons and its hours. Videos play muted on loop right in the recap. Tap a moment to open it full screen: swipe through the day, pinch or double-tap photos to zoom, and play videos with sound, a mute button and a seek bar.
- **Restore moments**: after a new phone or a reinstall, the calendar starts empty even though your moments are still in the gallery. Open *Settings → Restore moments*, tap *Restore* and allow the Karvo folder when Android shows it: every moment goes back on its day, without duplicates in your gallery. Photos and videos are kept together in the gallery's *Pictures/Karvo* album.
- **Share moments**: tap *Share* on a moment to send it to any app. Photos first pick a Karvo design, shown large over the blurred photo: **Frame** (9:16, story-sized: the photo in a tilted Karvo frame over a blurred copy of itself) or **Banner** (the whole photo with KARVO and the date along the bottom). Videos are shared as they are.
- **Instagram Stories**: in the share picker, **Story** opens Instagram's story editor with your moment already in place, full screen in either design.
- **Share from the day page**: every moment in a day's recap has a Share button, and tapping a photo grows it into the full-screen viewer, Share button and all.
- **Swipe between days**: in a day's recap, swipe to slide in the next or previous day, just like the photos.
- **Privacy policy**: *Settings → Privacy policy* opens it, in English and Italian. In short: everything stays on your phone.
- **Google Play build**: a separate build for Google Play that's updated by the Play Store, so it has no in-app updater and no internet access at all.

### Changed
- Karvo now targets Android 16 (API 36), as Google Play requires.

### Upgrading
- Install over Karvo 2.1 as usual: your lessons are kept.

## [2.1] — 2026-10-21

### Added
- **Paid months**: open a month and tick *Paid by the school* when you get paid (you pick the payment date). Months show a gold ✓ *Paid* or an amber *Partly paid* badge, and the Overview shows what's still **to be paid**. A lesson added to a month that's already paid is flagged, and the month becomes *Partly paid*.
- **Import from CSV**: *Settings → Import from CSV* adds lessons from a Karvo or MasterSki export — handy to bring your MasterSki lessons over or move to a new phone. Lessons already in Karvo are skipped, you see a preview first, and your current lessons are backed up before anything is added.
- **Seasons**: the Overview shows this season's hours and earnings, compared with last season at the same date, plus a folded list of every season. Pick the month your season starts in Settings (November by default).
- **Fingerprint unlock**: showing earnings asks for your fingerprint, face or phone PIN. On by default; turn it off in Settings.

### Changed
- CSV exports and backups have a new last column, `paid_on` (the date the school paid that lesson, empty if unpaid). Older files still import and restore; their lessons come in as unpaid.

### Upgrading
- Install over Karvo 2.0 as usual (the in-app update works): your lessons are kept and start as unpaid.

## [2.0] — 2026-10-21

### Changed
- **MasterSki is now Karvo.** New name everywhere: the app, the launcher icon label, the update dialog, the exported CSV file name (`karvo-lessons-YYYY-MM-DD.csv`) and the GitHub repository (`RexSAS/Karvo`).

### Upgrading
- Karvo is installed as a **new app** (package `com.karvo`), so MasterSki can't update into it and Karvo starts empty. Install `Karvo-2.0.apk`, then uninstall MasterSki. From now on Karvo offers its own updates inside the app.

## [1.3] — 2026-10-21

### Added
- **Animated splash screen**: the mountains rise and a gold sun appears while the app starts (Android 12+; older versions show the logo still).
- **Premium Alpine Night look**: a starry night sky with snow-lit ridges behind every screen; your total hours on a frosted-glass panel with the headline numbers tucked under it; solid deep-navy tiles everywhere else; the gold MasterSki emblem in the Overview header and a solid gold add button.
- **Swipe between pages**: swipe left and right to move between Lessons, Overview and Settings (swiping a lesson row still deletes it). Earnings hide and a typed rate is saved as soon as you swipe away.
- **Lessons grouped by month** in tiles, with each month's total hours in its header and the lesson count under the title.

### Changed
- Screen titles are left-aligned with a subtitle (today's date on Overview). Classic keeps the plain Material look with the same layout.

### Upgrading
- On 1.2 the app offers 1.3 by itself when you open it. On 1.0 or 1.1, install it by hand once — lessons and settings are kept.

## [1.2] — 2026-10-21

### Added
- **Automatic updates**: when the app starts, it checks GitHub for a newer release and asks whether to update. It backs up your lessons, downloads the new version and opens Android's installer. The first time, Android asks you to allow MasterSki to install apps.
- **Check for updates** in Settings, showing the installed version.
- **Backups**: up to 3 backups of your lessons are kept privately inside the app. One is made automatically before every update, and you can make one any time with *Back up now* (*Settings → Backups*).
- **Restore a backup**: two "accept the risk" steps, then an optional backup of your current lessons so the restore itself can be undone.

### Changed
- MasterSki now uses the internet **only** to check for and download updates from GitHub. Your lessons never leave the phone.

### Upgrading
- Install 1.2 by hand once (over 1.1 or 1.0 — lessons are kept). From 1.2 on, new versions are offered inside the app.

## [1.1] — 2026-10-21

### Added
- **Statistics on the Overview**: lessons this month, average lesson length, number of students, a 6-month hours chart (current month in gold) and your busiest weekdays.
- **Top students podium**: gold, silver and bronze medals for your top 3 students, plus places 4 and 5.
- **Alpine Night theme**: a premium dark navy and gold look, on by default. Choose *Classic* in Settings for the previous look.
- **Italiano / English**: the app follows your phone's language, or pick one in *Settings → Language*.
- **Delete confirmation**: swiping a lesson away now asks "Delete this lesson?" first. *Undo* is still there.

### Changed
- Statistics sit above the month list, which now has its own *Months* header.
- *Export to CSV* is now a settings row with an icon, so it no longer looks like a *Save* button.
- Month names are always capitalised (for example "Ottobre 2026").

### Privacy
- All amounts in the statistics stay hidden as `**** €` until you tap the eye, just like the rest of the app. Screen readers never announce hidden amounts.

### Upgrading
- Install 1.1 over 1.0: your lessons and settings are kept. No data migration is needed.

## [1.0] — 2026-10-21

First release: log lessons (date, duration, student, notes), monthly and lifetime hours, private earnings from an hourly rate, time zone setting, CSV export, fully offline.

[2.1]: https://github.com/RexSAS/Karvo/releases/tag/v2.1.0
[2.0]: https://github.com/RexSAS/Karvo/releases/tag/v2.0.0
[1.3]: https://github.com/RexSAS/Karvo/releases/tag/v1.3.0
[1.2]: https://github.com/RexSAS/Karvo/releases/tag/v1.2.0
[1.1]: https://github.com/RexSAS/Karvo/releases/tag/v1.1.0
[1.0]: https://github.com/RexSAS/Karvo/releases/tag/v1.0.0
