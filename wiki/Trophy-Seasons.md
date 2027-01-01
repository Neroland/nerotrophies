# Trophy Seasons

A Trophy Season is four weeks of challenges that anybody on the server can join, alone or with a crew. At the end you
get a medal for what you did, and it is a trophy you can put on show. Seasons work in singleplayer too.

![A Season Board and a Record Wall](https://raw.githubusercontent.com/Neroland/nerotrophies/main/art/demo/nerotrophies_demo_season.png)

## Join in

1. Craft a **Season Board** and hang it on a wall. Any board shows the same season.
2. Use the board and press **Join season**. Only what you do after joining counts.
3. Play. Challenges count by themselves, wherever you are. A notice tells you when you reach a step.

If no season is running, a server operator (or you, in your own world with cheats on) presses **Start a season** on the board.
After that, the next season starts by itself a week after the last one ends.

![The Season Board's screen](https://raw.githubusercontent.com/Neroland/nerotrophies/main/art/demo/nerotrophies_demo_season_board_screen.png)

## Challenges and points

- A season has up to **twelve challenges**, drawn from Minecraft and from the Nero mods installed on the server. No mod
  fills a season by itself, and challenges of the last season come back only when there is nothing else.
- Three open at the start, and three more each week. Once open, a challenge stays open until the season ends.
- Every challenge has **three steps**, and every step is one point: 36 points in all.
- Some challenges count only so much a day. The board says so.
- Nothing counts in creative or spectator mode.

## Medals

| Medal | Points | Trophy | Also |
|-------|--------|--------|------|
| Bronze | 8 | Bronze tier | |
| Silver | 18 | Silver tier | A season cabinet trim |
| Gold | 30 | Gold tier | A season cabinet trim |

With fewer than twelve challenges the medals need the same share of the points. A medal carries the number of its
season. Claim it in the [Trophy Book](Trophy-Book), under **Trophy Seasons**.

There are four season trims, Season Aurora, Season Ember, Season Tide and Season Royal. You get one that you do not have yet.

![Medals and Crew Cups](https://raw.githubusercontent.com/Neroland/nerotrophies/main/art/demo/nerotrophies_demo_awards.png)

## Crews

On the board's **Crew** tab, start a crew or join one with its code.

- A crew has two to six players. You pick its name and colour from a list.
- A crew's score is the sum of its **best three** members, so a small crew can win against a big one.
- Points you earned before joining a crew stay yours but do not count for it.
- The player who has been in the crew longest is its captain and can take others out.
- The crew with the best score wins the **Crew Cup**: every member who scored for it gets one in the crew's colour. At
  least two members must have scored.

Crews last one season.

## Hall of Records

A **Record Wall** shows the best the server has seen: most points in a season, the best crew, most gold medals, the
best result in each challenge, and the fastest times that mods such as NeroRuins report. Hang several side by side and
they join into one wall.

![A Record Wall](https://raw.githubusercontent.com/Neroland/nerotrophies/main/art/gallery/nerotrophies_gallery_10_season_records.png)

**Your name is not shown unless you ask for it.** Until you tick **Show my name in the hall** on the Season Board (or run
`/nerotrophies hall on`), you appear as "Anonymous" in the standings and your results are not entered as records. Switch it off
again and your records leave the hall at once.

## Recipes

| Block | Recipe |
|-------|--------|
| Season Board | Iron nuggets in the corners, iron ingots on three sides, glowstone below, a clock in the centre |
| Record Wall (4) | Iron nuggets in the corners, glowstone above, iron ingots left and right, purple wool below, a book in the centre |

## For server owners

The settings are on [Config](Config): how long a season lasts, whether the next one starts by itself, which mods or
challenges to leave out, and coins for medals (none by default). The commands are on [Commands](Commands): start, end or stop a
season, and remove a record.

Times are real time, so a season goes on while the server is off. What a season counts is deleted when it ends; see [Privacy](Privacy).

To add challenges of your own, see [Adding Challenges](Adding-Challenges).
