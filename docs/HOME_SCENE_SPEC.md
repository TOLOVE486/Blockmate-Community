# Home scene design

## 1. Hard constraints

- Java only, drawn with `Canvas` / `Paint` / `Path` (same approach as `ui.building.BuildingView`). No new Gradle dependencies, no Lottie, no image downloads, no copied photos.
- All money text via `util.Money.format`. All user-facing text in `values/strings.xml` **and** `values-zh/strings.xml`.
- Data only through `RepositoryProvider.get(...)`, `ui.Session`, `SettlementService`. Navigation via the existing `Navigator.show(Screen.X)`.
- Colours: reuse `ui.PersonColors.forPerson(id)` for each person's shirt, so avatars match the bill share bars.

## 2. What the user sees (portrait phone)

```
┌───────────────────────────────┐
│ Alex · Unit 508               │  header (keep, smaller)
├───────────────────────────────┤
│  [page 1: Our flat]           │  scene height 450dp, two pages wide,
│   window   ▢ notice board     │  horizontal swipe snaps to a page
│        (bubble) (bubble)      │
│         Luca          ← stand │
│   (bubble)    (bubble)        │
│   [You] Alex   Mia ← sofa     │
│  ════ sofa ════        🚪 door │  moved-out person with balance stands at door
│  ░░░░ rug / wooden floor ░░░░ │
├───────────────────────────────┤
│            ● ○                │  page dots
├──────────┬──────────┬─────────┤
│ Rent     │ Notices  │ Market  │  compact cards (one row)
│ paid →   │ 1 unread │ 0 floor │
└──────────┴──────────┴─────────┘
```

Page 2 "Building board": a large wooden board fills the wall; the next event is pinned as a paper card with a cartoon pizza (if it is a pizza event), its title, day and location; up to two other notices as small pinned notes.

Palette (warm, like a sunny brick living room): wall beige `#E9DCC9` with faint brick lines `#D8C6AE`, floor wood `#B98A5E`, rug cream `#F3EBDD`, sofa blue-grey `#5B6B82` (cushions `#6E7F97`), board wood `#9C6B3F` with darker frame `#7A5230`, paper `#FFF8E7`, window glass `#CFE3EA` with white frame, red `#C3553A`, green `#2A8C7C`, grey `#8A8F98`.

## 3. Characters

- Simple friendly figure: round head (neutral skin `#F2D2B6`), short hair arc, rounded-rect body in `PersonColors.forPerson(id)`, stick arms/legs (2.5dp stroke). Seated pose: legs bent forward over the sofa seat. Standing pose: full legs.
- Name label as a small pill under the figure. Current user gets a "You" tag (accent outline).
- Placement (residents of the current unit, sorted: current user first, then by id):
  1. First two **in residency today** → seated on the sofa (left/right cushion).
  2. Next two in residency → standing behind the sofa.
  3. Residents who **moved out but have a non-zero balance** → standing by the door at the right edge, 50% alpha, tag "moved out".
  4. Moved-out and settled → not shown. More than 5 people → show 5, the rest summarised as "+N" on the door.
- Landlord identity: page 1 shows an empty sofa with "Viewing as building manager" and page 2 as normal (or skip the scene and keep the old Home for the landlord — acceptable).

## 4. Speech bubbles — the core (pure-Java model, unit-tested)

Create `ui.home.FlatSceneModel` with **no Android imports**:

```java
public static List<PersonBubble> build(List<Person> residents, long viewerId,
                                       List<Transfer> transfers, LocalDate today)
// PersonBubble { long personId; String name; Slot slot (SEAT_1, SEAT_2, STAND_1, STAND_2, DOOR);
//                boolean isViewer; boolean movedOut; Tone tone (RED, GREEN, GREY);
//                Kind kind; long counterpartId; long cents; int extraCount; }
// Kind: VIEWER_OWES, VIEWER_IS_OWED, OTHER_OWES, OTHER_GETS, SETTLED
```

Rules (transfers come from `SettlementService.simplified(unitId)`):

| Who | Condition | Bubble (EN) | Tone |
| --- | --- | --- | --- |
| Viewer | viewer is `fromId` of ≥1 transfer | "You owe Noah $69.34" (largest; "+1 more" if several) | red dot |
| Viewer | viewer is `toId` only | "Mia owes you $37.14" (largest; "+N more") | green dot |
| Other | person is `fromId` | "Owes Alex $107.10" | red |
| Other | person is `toId` only | "Gets $37.14" (sum of incoming) | green |
| Anyone | no transfers | "All settled" | grey |

Tests (`FlatSceneModelTest`): viewer owes; viewer is owed; several transfers → largest + extraCount; settled person; moved-out person with balance goes to DOOR, settled moved-out excluded; seat order puts viewer first; the demo state (late gas bill + Mia confirms payment 3) gives Noah red "Owes Alex $107.10" with "+1 more" and Luca "All settled".

String resources with placeholders, e.g. `scene_you_owe` = "You owe %1$s %2$s", zh "你欠 %1$s %2$s"; `scene_owes_you` = "%1$s owes you %2$s" / "%1$s 欠你 %2$s"; `scene_owes` = "Owes %1$s %2$s" / "欠 %1$s %2$s"; `scene_gets` = "Gets %1$s" / "应收 %1$s"; `scene_settled` = "All settled" / "已结清"; `scene_more` = "+%1$d more" / "另有 %1$d 笔"; `scene_you` = "You" / "我"; `scene_moved_out` = "moved out" / "已搬走"; `scene_page_flat` = "Our flat" / "我们家"; `scene_page_board` = "Building board" / "楼内公告"; `scene_next_event` = "Next: %1$s" / "下一场：%1$s".

Bubble drawing: rounded rect (12dp radius) + small tail pointing to the head; 8dp coloured dot at the left; text 13sp, single line, ellipsize to max 46% of page width. Seated bubbles sit just above heads; standing bubbles sit higher, so the two rows never overlap. If a bubble would leave the page, clamp it inside.

## 5. Next event on the boards

- Next event = the earliest notice with `date >= today`, preferring `NoticeKind.EVENT`; fall back to the earliest upcoming notice.
- `isPizza` = title contains "pizza" (case-insensitive) or "披萨".
- Pizza drawing (page 2, ~120dp): crust circle `#E1A95F`, sauce circle `#C3553A`, cheese `#F6D47A`, 6 slice lines, 5 pepperoni dots. Non-pizza events get a simple calendar icon instead.
- Page 1 small board shows only "Next: Pizza night · Fri".

**Seed change** (`DemoSeed`): notice 3 becomes title "Pizza night in the common room", body "Free pizza from 6pm. Bring your flatmates.", location "Ground floor common room", kind EVENT, date = the next Friday strictly after today (`today.with(TemporalAdjusters.next(DayOfWeek.FRIDAY))`). Update any test that asserts the old title.

## 6. Interaction

- Scene lives in a `HorizontalScrollView` (scrollbars off) containing `LivingRoomView` whose width = 2 × viewport width. On `ACTION_UP`, `smoothScrollTo` the nearest page; update the page dots.
- `LivingRoomView.onTouchEvent`: on single tap (use `GestureDetector`), hit-test person rectangles → `Screen.SETTLE`; board / pizza rectangles → `Screen.NOTICES`. Don't consume horizontal drags (let the scroll view pan).
- `contentDescription` = all bubbles joined in one sentence, for accessibility.

## 7. Implementation notes

- `LivingRoomView extends View`; `setModel(List<PersonBubble>, NoticeSummary)` then `invalidate()`.
- Precompute paths in `onSizeChanged`; no `new` in `onDraw` (pre-allocate `Paint`, `RectF`, `Path`).
- Javadoc the class: layout in two pages, painter's order (wall → window/board → standing people → sofa back → seated people → sofa front/arms → bubbles), O(n) drawing per frame for n people.
- `HomeFragment`: replace `card_balance` with the scene + dots; turn the three remaining cards into one horizontal row of compact cards; refresh everything in `onResume` (so it updates after confirming a payment or switching identity/language).
