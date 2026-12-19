# Treasure Road Bible

A Bible story app for children (King James Version). Version 1.9.6 has three books: all of Genesis, chapters 1 to 50, in 83 children's stories, all of Exodus, chapters 1 to 40, in 37 stories, and 38 parables of Jesus, with every story unlocked.

## 1.9.6 - coloring and tracing pages cleaned up

- Color it outlines are drawn once: colours are taken from inside the picture's shaded rim, and each shape is filled white before its outline, so edges are single lines instead of double, wobbly ones. Lines are smoothed, and thin parts (stems, horns, feet) are kept.
- Pictures that are only drawn in code (harp, man, rays and others) are now outlined the same way, so they also get a clean trace and color shape.
- Trace it: the word is in light grey letters on handwriting lines, with a second set of lines to write it alone, then a name line.
- The rest of a color page becomes a "Draw your favorite part of the story" box instead of empty paper. A single picture in the last row is centred.
- Actual Android build and device verification still required.

## 1.9.5 - clean coloring and tracing, free and premium

- Free for every child: every story complete, the Bible passage, the memory verse, the quiz, My Journal and one game per story. The free game changes from story to story (Fill in the Verse, Match It, Maze, Word Search, Color It, Trace It, Story Order, Verse Scramble, Jigsaw, Felt Board), so a child can try every kind.
- Premium: all the games in every story, the DVBS and Sunday School planners and the printable PDF lessons. A locked game shows a star; a child who taps it is told to ask a grown-up, and buying is never offered to a child.
- Premium is not sold yet (Premium.SELLING = false), so everything stays open. Grown-ups > Premium (testing) > Preview the free app shows what a child without premium gets.
- New Outline.java makes clean outlines from the app's own object pictures (46 of them). Trace It in the app and in the PDF now uses the real outline of the picture, with the picture faintly behind it in the app. Pictures without an image keep the old drawn shape.
- PDF Color it page: large clean outlines of the story's objects with their names, instead of the drawn doodle scene. A story with fewer than two such pictures keeps the old scene. Trace it also has the word in dotted letters to trace.
- PDF: Match it icons are bigger and sit on a pale blue disc; stories and Bible passages start on the same page when there is room, so fewer half-empty pages.
- Fill in the Verse blanks the word everywhere it appears in the verse (5 verses had it twice: 37.2, 39.1, 41.3, 42.1, 47.1).
- Match pictures checked against the KJV text: The Pearl of Great Price had a camel that is not in Matthew 13; The Marriage Feast had a door that is not in Matthew 22; seven others got a closer picture or label.
- Actual Android build and device verification still required: the outline maker was run on a computer on all 46 pictures; the new pages were not seen on a phone.

## 1.9.4 - printable lesson kit, no cut or split questions

- Every puzzle, quiz question, verse scramble, story-order row and answer-key entry is now kept whole: the app measures each piece first, shrinks it a little if it will not fit, or moves all of it to the next page. Nothing is cut in half and no answer is pushed away from its puzzle.
- Match-it words and the FINISH square wrap or are left out instead of being cut off ("Dust of the gr..." is fixed). The verse scramble has one answer box for each piece. Quiz answers have round tick boxes.
- Pictures are resized to 720 pixels wide and stored once; story-order thumbnails are small copies. A lesson PDF should be about 9-10 MB instead of about 42 MB (estimate from the real pictures, to be confirmed on a phone).
- Intro and lesson guide use run-in headings in two columns so they fit one page; verses are never split across pages; text is shrunk up to 13 percent when that saves a nearly empty page.
- Light icons (rays, sun, cloud) sit on a pale disc so they can be seen on paper. In The Seven Days of Creation the Day 7 (rest) match picture is now a bed instead of the sun.
- Actual Android build and device verification still required: the page-fitting logic was tested on a computer with made-up block sizes and the puzzle logic on all 158 stories, but the PDF has not been opened on a phone yet.

## 1.9.3 - printable lesson kit

- Each lesson page has a new button, Save lesson as PDF to print. The teacher ticks the parts to print (all ticked by default), the app makes the PDF on the phone with Android's own PdfDocument (no library, no internet) and the phone's Save screen stores it. No storage permission is needed.
- The kit lets a teacher whose children have no phones teach the whole lesson from paper: cover, introduction and lesson guide with the story map, story pages with the felt pictures, the full KJV passage with the words of Jesus in red, words to know, word search, fill in the verse, maze, match it, quiz, verse scramble, story order, a coloring page, a tracing page, the Treasure Road board game, an answer key and a take-home page.
- Paper size is US Letter; it prints on A4 with Fit to page. Felt board, jigsaw, sword drill and the journal stickers stay in the app.
- Actual Android build and device verification still required: the PDF code compiles and its puzzle logic was checked on a computer, but the PDF has not been opened on a phone yet.

## 1.9.2 - graphical assets

- Bundled transparent Noto Emoji raster icons plus original Bible-themed vector symbols. No network permission or new libraries. Credits in the Grown-ups About section and assets/licenses.
- Navigation, map stops, game cards, activity cards and compatible journal stickers use image assets. Precise matching objects keep the existing rendering if no appropriate asset exists; felt board, tracing and coloring retain functional art.
- Map banners prefer an optional cover image; if absent they use an existing painted story image. If no painted image exists, no decorative banner is shown.
- The builder accepts named picture ZIPs (for example 25.1-3.jpg or cover-parables.png) as well as original Canva numbered JPG ZIPs. Existing named originals are not overwritten by imported ZIPs. For intentional repaints, keep a backup and replace the original loose file manually.
- Actual Android build and device verification still required.

## 1.9.1 - adaptive display update

- Compact windows retain bottom navigation; expanded or short wide windows use a left navigation rail.
- Home and game grids adapt to width; wide story hubs show artwork and activities side by side.
- Reader, map and games adapt their two panes to measured space without restarting the active activity on rotation.
- Smaller landscape header and less crowded drawing controls. Existing Bible content and progress keys are unchanged.
- This is a layout-only update; device testing is required before publishing.

## Build
Run `BUILD.bat`. It makes `dist/TreasureRoadBible-1.9.2.aab` (for Google Play) and `dist/TreasureRoadBible-1.9.2.apk` (to try on a phone), signed with your upload key.

The upload key is kept outside this folder, in `D:\Android Project\Garden-Signing`. Back it up with its password. Never upload it anywhere public.

## Pictures
Drag the Canva ZIP files onto `BUILD.bat` (keep their names), or put pictures in `art/` yourself (names like `1.1-6.png` or `25.1-1.png`).

## Google Play
See the `play/` folder.

## Lesson planner (premium, unlocked for testing)

Grown-ups corner: DVBS calendar (1 to 10 days) and Sunday School calendar (52 weeks). The teacher picks the dates.
Lesson text lives in `stories.json`. To lock it once billing is added, set `PREMIUM_LOCKED` in `MainActivity`.

## Games added in 1.3.0

Felt Board, Jigsaw, Story Order and Verse Scramble for every story, and Sword Drill on the Games tab.

## 1.4.0

New name (Treasure Road Bible), new icon, app ID `com.ajleveriza.treasureroad`, flat-roofed houses. Genesis: Garden to Goshen is the first book. The Java package and project folder keep their old names on purpose.

## 1.5.0

Second book: The Parables of Jesus (38 parables in 8 groups), with all the story activities, a map, 39 weekly lessons and 10 DVBS days. Buttons on Home, Map, Games and both planners switch between the books.

The words of Jesus are in red. The KJV file used to build the text does not mark them, so they were marked verse by verse; narration stays black. Genesis has none, except two verses quoted under "Points to Jesus" in the lesson plans (Matthew 24:37 and John 1:51).

## 1.9.0

- Exodus is complete, chapters 1 to 40, in 37 stories with 10 DVBS days. Long laws and building details are told briefly.
- Exodus 21:1-22:20 and 32:25-29 are in the Grown-ups corner for teachers to read first.
- BUILD.bat also takes the ZIPs of Treasure Road Genesis 2 (the rest of Genesis), Treasure Road Exodus 2 (Exodus 37.1-1 to 45.2-2) and Treasure Road Exodus 3 (Exodus 45.2-3 to 47.3-4), so every Exodus page has a painted picture.
- Four pictures were repainted on 16 December 2026 (9.2-1, 9.2-3, 10.1-3 and 35.3-3). BUILD.bat moves the old copies to art_old and asks for two new ZIPs: Treasure Road Exodus 1 and Treasure Road Genesis Fixes.
- Pictures are saved smaller (1200 px wide) to keep the download small.

## 1.8.0

- Third book: Exodus 1:1 to 6:13 (9 stories, 38 felt pictures, 9 weekly lessons, 9 DVBS days). Exodus 4:24-26 is in the Grown-ups corner.
- Every story starts with a card: People, Place, a map and What we will learn. Teacher lessons have the same card at the top.
- One map (`assets/map.json`, Natural Earth, public domain) is drawn in the app, with present-day coasts and rivers. Stories whose place is not certain have no map.
- BUILD.bat also takes the ZIP of Treasure Road Exodus 1.

## 1.7.1

- Six Genesis pictures repainted to match the Bible text: 2.2-1, 2.4-2, 3.2-1, 3.5-2, 5.1-3 and 5.4-3.
- The builder moves the old copies to `art_old` and takes the new ones from a fresh Genesis download.

## 1.7.0

- Every parable is now told to the end: 22 new pages with felt pictures (136 parable pages).
- BUILD.bat takes four Canva ZIP files: Genesis and Treasure Road Parables 1, 2 and 3. Keep their names. Pages 27.2-1 and 27.2-2 are now in Parables 3.

## 1.6.0

- Felt board pictures for the Parables of Jesus: all 114 pages. Save pages 27.2-1 and 27.2-2 into `art/` under those names.
- BUILD.bat takes three Canva ZIP files: Genesis, Treasure Road Parables 1 and Treasure Road Parables 2. Keep their names.

## 1.5.1

Accuracy check against the King James text: story lines, one quiz question, the glossary and many drawn pictures were corrected.
Six felt pictures are held back until they are redone; the app shows the drawn picture instead. The list is `$HeldPictures` in `build.ps1`.
