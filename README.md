# Treasure Road Bible

A Bible story app for children (King James Version). Version 1.5.1 has two books: all of Genesis, chapters 1 to 50, in 83 children's stories, and 38 parables of Jesus, with every story unlocked.

## Build
Run `BUILD.bat`. It makes `dist/TreasureRoadBible-1.5.1.aab` (for Google Play) and `dist/TreasureRoadBible-1.5.1.apk` (to try on a phone), signed with your upload key.

The upload key is kept outside this folder, in `D:\Android Project\Garden-Signing`. Back it up with its password. Never upload it anywhere public.

## Pictures
Put the 63 felt board pictures in `art/` (names like `1.1-6.png`), or drag the Canva ZIP onto `BUILD.bat`.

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

## 1.5.1

Accuracy check against the King James text: story lines, one quiz question, the glossary and many drawn pictures were corrected.
Six felt pictures are held back until they are redone; the app shows the drawn picture instead. The list is `$HeldPictures` in `build.ps1`.
