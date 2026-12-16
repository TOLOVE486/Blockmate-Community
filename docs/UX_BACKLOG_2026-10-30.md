# UX backlog — 2026-10-30

## Status (1 Nov 2026)

| Item | Status |
| --- | --- |
| 1. Settle-up navigation | Done: Back to Home button and snackbar action; plus a toolbar back arrow on every screen except Building |
| 2. Interactive building | Partly done: only occupied units are lit (own unit bright, neighbours dimmer); tapping one shows avatar bubbles and first names, with "Open my home" for your own unit. Not done: room view, custom avatars, transition animation |
| 3. Market imagery | Partly done: local photos for the chair and desk in the list and detail sheet. Other listings have no photo yet |
| 4. Bills visual | Replaced by a simpler option A: a per-person share bar with legend in the bill detail. The bubble overview is not built |
| 5. Design principles | Followed: offline images, EN + ZH strings, one colour per person shared by avatars and the share bar |

## 1. Settle-up navigation

- After tapping **I've paid**, the page needs a clear way to return to Home.
- Review the complete post-payment flow rather than relying only on Android Back.
- Possible later options: a visible "Back to Home" action, a success state with a Home action, or clearer navigation chrome.

## 2. Interactive building and resident rooms

- A lit window should consistently mean that the room has a resident.
- Every lit window should be tappable, not only the current person's room.
- Tapping a lit window should open an intermediate resident/room view showing:
  - the resident's name;
  - a simple predefined avatar;
  - basic room/residency information that is appropriate to expose.
- From that view, the user can move into the relevant room/home experience.
- The building → window → resident/room transition should feel continuous, with a deliberate transition animation.
- The final building art direction is still undecided. Keep the current isometric view for now and revisit styling later.

## 3. Market / furniture presentation

- Furniture and second-hand listings should be more visual.
- The product image should occupy a large part of the screen/card.
- Information and actions should be secondary to the image, while remaining clear and usable.
- Use predefined local images so the app stays offline.

## 4. Bills visual redesign

- Explore a clean bubble-based overview inspired by the Apple Watch visual language.
- Larger bill amounts should appear as larger bubbles; smaller amounts as smaller bubbles.
- Keep the UI minimal and spacious while preserving exact amounts, categories, dates and accessibility.
- Bubble size must use a bounded scale so one large bill does not make smaller bills impossible to tap or read.
- The bubble overview should complement, not replace, the detailed list and split breakdown used to review a bill.

## 5. Design principles to preserve

- Offline-first; no network image dependencies.
- English and Chinese strings remain complete.
- Visual changes must not obscure the core demo: bill breakdown, append-only ledger, simplified transfers and rent confirmation.
- Prefer a coherent visual system across Building, Home, Bills, Rent, Notices and Market rather than isolated redesigns.

## Suggested later order

1. Fix Settle-up navigation (small, high-impact usability issue).
2. Define the shared visual language and avatar/image asset style.
3. Prototype the interactive building-to-resident transition.
4. Redesign Market around large local product imagery.
5. Prototype the bill bubble overview while retaining an accessible list/detail fallback.
