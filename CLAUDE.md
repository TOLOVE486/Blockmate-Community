# Blockmate — instructions for Claude Code

Blockmate is an **offline Android app in Java** for one apartment building. It splits shared bills by who actually lived there and who actually took part, then turns everyone's debts into at most n−1 transfers. It also tracks rent against each lease, shows building notices, and runs a building-only second-hand board in English and Chinese.

## Implementation rules

1. **Java only.** No Kotlin files, no Compose, no `.kts` build scripts.
2. **Offline.** Never add the `INTERNET` permission or any network library.
3. **Runs on a fresh Android Virtual Device** (API 34). minSdk 26, so `java.time.LocalDate` is fine.
4. **Money is `long` cents.** Never use `double` or `float` for money. Format with `util.Money.format(cents)` → `"$12.30"`.
5. **The ledger is append-only.** Never update or delete a `LedgerEntry`; corrections are new entries.
6. **Pages never touch DAOs.** Pages use `RepositoryProvider.get(context)` for data and `SettlementService` for anything that changes money.
7. **`engine` imports nothing from `android.*` or `androidx.*`.** Every engine class has JUnit tests.
8. **Don't change public signatures in `data/` or `model/` without saying so in the commit message.**
9. After every change, run `./gradlew testDebugUnitTest assembleDebug`. Only commit when both pass.
10. Comments explain *why*. Every engine class gets a Javadoc that names the algorithm and its time complexity.

## Commands

```bash
./gradlew testDebugUnitTest          # JVM tests (engine, data, model)
./gradlew connectedDebugAndroidTest  # Room contract test, needs a running emulator
./gradlew assembleDebug              # APK -> app/build/outputs/apk/debug/app-debug.apk
```

Read `docs/DATA_LAYER_README.md` before touching `data/`.

## Engine specification

Dates are inclusive. "Residency" runs from `moveIn` to `moveOut`, where null means still living there. An absence is a span of days a resident registered as away.

### Splitting — `engine.Money`, `engine.bill.*`

- `Money.allocate(long amount, Map<Long, Long> weights)` returns `personId → cents`, summing exactly to `amount`:
  - Give each person `floor(amount * w / W)`.
  - Hand the leftover cents one at a time, in descending order of the exact remainder `(amount * w) % W`.
  - Break ties by smaller `personId`.
  - Use long arithmetic only.
- `abstract class Bill` has a `BillRecord` and `abstract Map<Long, Long> computeShares(UnitTimeline t)`. `BillFactory.from(BillRecord, List<BillParticipant>)` picks the subclass by `kind`.
- **Per-day weight:** each day gives 840 units, split evenly as 840/k to the k people who share that day. (840 = lcm(1..8); a unit holds at most 8 people.)
- `TenancyBill` (internet): the day goes to `inResidencyOn(d)`, ignoring absences. If nobody is in residency, the payer takes the day.
- `UsageBill` (electricity, water, gas): the day goes to `presentOn(d)`. If nobody is present, use `inResidencyOn(d)`. If still nobody, the payer takes the day.
- `SharedExpense` (groceries, dining): one date. If every participant has `customAmountCents`, use those amounts. Otherwise split equally with `allocate` (weight 1 each). The payer may or may not be a participant.
- `SplitBreakdown.of(bill, timeline)` returns consecutive intervals `{from, to, days, peopleIds, centsPerPerson}`. The bill detail screen shows this table.
- **Required tests** (design doc §3):
  - Example 1: $90 usage bill, 11/1–11/30, A/B/C, C away 11/11–11/20 → A $35, B $35, C $20.
  - Example 2: $60 tenancy bill, 11/1–11/30, C moves out 11/20 → A $23.34, B $23.33, C $13.33.

### Ledger — `engine.LedgerService`

Every amount is positive; the direction is given by `fromId → toId`.

| Type | Meaning | Net effect |
| --- | --- |
| `CHARGE`, `ADJUSTMENT` | `from` owes `to` | `from` −a, `to` +a |
| `REVERSAL`, `WAIVER`, `PAYMENT` | offset a debt from `from` to `to` (for PAYMENT, `from` is the person who paid) | `from` +a, `to` −a |

Methods:

- `post(bill, timeline, today)`: one `CHARGE` (person → payer) for each person other than the payer whose share is > 0.
- `posted(billId, person, entries)` = CHARGE(p→payer) + ADJUSTMENT(p→payer) − ADJUSTMENT(payer→p) − REVERSAL(p→payer) − WAIVER(p→payer).
- `reconcile(bill, timeline, entries, waivedIds, today, reason)`:
  - Only for ACTIVE TENANCY and USAGE bills.
  - Compare over the people in the target shares ∪ the people already posted.
  - Target share is 0 for the payer and for waived people.
  - `diff = target − posted`. If diff > 0, append `ADJUSTMENT` person→payer. If diff < 0, append `ADJUSTMENT` payer→person for |diff|. Put `reason` in the memo.
- `waive(bill, person, entries)`: append `WAIVER` person→payer for the amount currently posted. The caller also runs `repo.setWaived`.
- `reverse(bill, entries)`: for each debtor, take what is still posted. If positive, append a `REVERSAL` for it. If negative, append an `ADJUSTMENT` person→payer for |x|. Then the bill becomes REVERSED.
- `netBalances(entries)`: sums to 0 (assert this in a test). `pairwise(entries)` returns the net debt for each pair.
- `engine.EngineLedgerBootstrap implements LedgerBootstrap`: posts every ACTIVE bill in every unit, plus one `PAYMENT` for every CONFIRMED payment. Register it in `BlockmateApp.onCreate()` with `RepositoryProvider.setLedgerBootstrap(...)`.

### Settlement — `engine.DebtSimplifier`

- `simplify(Map<Long, Long> net)` returns `List<Transfer{fromId, toId, cents}>`.
- Put creditors in one `PriorityQueue` and debtors in another, both max-first.
- Pop the largest of each and transfer `min(credit, debt)`. Push back whoever has a remainder.
- Break ties by id so the result is deterministic.
- At most n−1 transfers. **Never call it "optimal"**: the true minimum is NP-hard.

### Rent — `engine.RentCalculator`

`statusOn(agreement, payments, today)` returns `RentStatus`:

- **Period start S(i):** weekly `start.plusWeeks(i)`, fortnightly `plusWeeks(2*i)`, monthly `plusMonths(i)`. Always compute from `start`; never chain.
- **Periods:**
  - Total periods N = number of i with S(i) ≤ endDate.
  - Started periods = number of i with S(i) ≤ today, capped at N.
  - due = started × R.
- **Paid:**
  - C = the sum of CONFIRMED payments. PENDING payments are reported separately.
  - k = ⌊C / R⌋ fully paid periods. `paidUpTo` = S(k) − 1 day, or endDate if k ≥ N.
- **Owed:**
  - `arrears = max(0, due − C)`. If arrears > 0, `daysOverdue = today − S(k)`.
  - `nextDue = S(k)`, or null if k ≥ N.
  - `credit = max(0, C − N·R)`.
- **State:** `IN_ARREARS`, `DUE_TODAY`, `DUE_SOON` (≤ 3 days), `UP_TO_DATE`, or `PAID_OFF`.
- **Required test** (today 10/17, weekly $350 from Mon 10/5):
  - C = $350 → paid to 10/11, owing $350, 5 days overdue.
  - C = $700 → paid to 10/18, next due 10/19.
  - C = $1,050 → paid to 10/25, next due 10/26.

### Roommate settlements

It wraps the repository and the engine:

- `addBill(record, participants)` saves the bill and posts it.
- `recordPayment(...)` creates a PENDING payment.
- `confirmPayment(id)` sets CONFIRMED and appends the PAYMENT entry. `rejectPayment(id)` sets REJECTED.
- `addAbsence`, `updateAbsence` and `updatePerson` each run `reconcileUnit(unitId, reason)` afterwards.
- `waive(billId, personId)` and `correct(billId, newRecord, participants)` cover the ledger fixes.
- Read methods: `balances(unitId)`, `pairwise(unitId)`, `simplified(unitId)`, `breakdown(billId)`.

### Settlement regression test

Steps:

1. Start a `FakeRepository` with `EngineLedgerBootstrap`, today = 2026-10-18.
2. `addBill(DemoSeed.lateGasBill(today))`.
3. `confirmPayment(3)`.

Expected:

- Net balances: Alex +10710, Mia +3714, Noah −14424, Luca 0.
- `simplified` gives exactly 2 transfers: Noah → Alex 10710 and Noah → Mia 3714.

## Screens (Fragments in one `MainActivity`, Material Components, ViewBinding)

| Screen | Content |
| --- | --- |
| Building | Custom `View`. Draws the isometric tower on a `Canvas` with our own projection (see `docs/reference/web_prototype.html`). Painter's sort. Tap hit-test with point-in-polygon. The user's unit is lit; tapping it opens Home. |
| Home | Cards: my net balance → Settle up; rent status → Rent; unread notices → Notices; listings on my floor → Market. Overflow menu "Demo tools": add late gas bill, reset demo data. |
| Bills | List of bills. Detail shows the `SplitBreakdown` table and shares. Add-bill form: category → kind, dates, amount, payer, participants (shared only). |
| Settle up | Net balances. Toggle between pairwise debts and simplified transfers, with the transfer count shown large. "I've paid" creates a pending payment; a list of payments waiting for my confirmation has Confirm and Reject. |
| Rent | Tenant view: paid-to date, next due, arrears, pending, log a payment. Landlord view: all tenants, arrears first, confirm or reject. |
| Notices | List and detail. Opening a notice marks it read. |
| Market | Sorted by floor distance from my unit. Enum fields come from strings. A free-text note in another language is labelled "Written in …". Status buttons go through `ListingStatus.transitionTo`; an invalid move shows the exception message as a Snackbar. |

- **Navigation:**
  - Resident bottom nav: Home · Bills · Notices · Market.
  - Landlord bottom nav: Rent · Notices · Market.
  - Toolbar: a "Viewing as" spinner listing all people, and an EN/中文 toggle.
- **Identity:** save the current personId in SharedPreferences. Switching identity applies that person's `language`, and the toggle can override it. Use `AppCompatDelegate.setApplicationLocales`.
- **Strings:** every user-facing string goes in `res/values/strings.xml` and `res/values-zh/strings.xml`, including every enum value (`category_DESK`, `condition_USED`, …).
- **Look:** one theme, one accent colour, no custom fonts. Consistent list rows beat fancy screens.
