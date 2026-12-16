# Contributions

Three students built Blockmate. This log credits the original work by role. A separate private archive preserves the full Git history and author records. The first commit here imports the completed team project for portfolio review. Names in the demo are fictional.

## Interface developer

| Area | Work and verification |
| --- | --- |
| Project setup | Configured the Java Android project, integrated the shared data layer and set up Room dependencies. |
| App shell | Built navigation, the role and language switchers, date and currency formatting, and money formatting tests. |
| Building | Implemented isometric projection, Canvas rendering, polygon hit testing and geometry tests. |
| Home | Added balance, rent, notice and marketplace summaries and demo controls. |
| Market | Sorted listings by floor proximity, added reservation and sale transitions, and tested ordering. |
| Integration | Reviewed the integrated app, added a return action after settlement, tested payment navigation and stabilized the walkthrough during locale and dialog changes. |
| UI refinements | Added toolbar navigation, resident details, listing photos and the share bar. Tested the building scene, resident list and back navigation. |
| Living room | Implemented the room and event board, the scene model and tests for placement and balance bubbles. |

## Billing developer

| Area | Work and verification |
| --- | --- |
| Bill splitting | Implemented weighted allocation, largest-remainder rounding, tenancy and usage bills, shared expenses and breakdown tests. |
| Ledger | Implemented append-only entries and initial ledger generation, with ledger tests. |
| Settlement | Implemented posting, confirmation, balance calculation and retroactive adjustments, with service tests. |
| Bills | Built the bill list, details and creation form and tested amount parsing. |
| Settle up | Built the balance and pairwise debt views, payment controls, Home balance and late-bill demo integration. |

## Portfolio author

| Area | Work and verification |
| --- | --- |
| Transfer suggestions and rent | Added deterministic debt simplification, immutable transfers, settlement integration and anchored rent calculations. Added nine JVM tests, including 200 seeded random cases within one test. |
| Storage | Enabled the existing Room implementation. Tested the production provider, file-backed persistence and demo reset. |
| Rent | Implemented tenant and landlord views, access checks, payment transitions, arrears ordering and Home summary. Added four service tests. |
| Notices | Added bilingual notice details, per-person read status and unread counts. Added tests for notices, rent and transfer suggestions and corrected the unread notice fixture. |
| Delivery | Wrote the original eight-step Espresso walkthrough and documented setup, offline behavior and validation. |
| Portfolio documentation | Documented the team's contributions, anonymized the sample identities, removed private project materials and prepared a separate portfolio with Android screenshots. |

The initial data layer was developed with AI assistance. The portfolio author used Codex for implementation, testing and documentation.
