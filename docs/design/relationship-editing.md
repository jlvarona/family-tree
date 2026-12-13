# Relationship editing contract (E8, Milestone A)

FT-110's deliverable: how a person adds, edits and removes a family relationship by
working from the people they recognize. It is the contract FT-113, FT-114, FT-115,
FT-116–FT-118 and FT-120 build to, and its scenarios are FT-121's release checks.
Planning only: nothing here changes the implemented app, API or schema until those
stories ship.

- **Prototype:** [`docs/prototypes/relationship-editing/index.html`](../prototypes/relationship-editing/index.html)
  (open it in a browser; also published as a private page for review). It simulates
  everything in the page: no server, invented people.
- **Epic and stories:** [E8 in the delivery log](../delivery-log.md#e8--intuitive-relationship-editing-draft).
- **Decisions:** [decisions table](../concept-architecture.md), "Relationship editing contract (FT-110)".

## 1. Decisions (user, 2026-12-02)

| Topic | Decision |
| --- | --- |
| Partner vocabulary | Types **Marriage / Partnership / Unknown**. Whether the relationship **ended** is its own choice (*Not ended, or not known* / *Ended*), so a known ending with an unknown date can be recorded. When ended: an optional end date and **How it ended**: Unknown (default) / Divorce / Separation / Death of a partner. An end date never implies a reason, and no date is ever invented. Existing `DIVORCED` unions become Marriage + ended + Divorce through a new migration, keeping their end date as stored, including none (see §9). Revised after the PR #38 review: replaces "end reason shown only with an end date" and the *Not recorded* option. |
| Child's relationship | **No default**: the person must choose. Labels **Biological / Adopted / Step / Foster** (ES: *Biológica / Adopción / Hijastro/a / Acogida*), replacing today's "Birth". In Milestone A it is one value for the child's link to the family, labelled as applying to both parents. |
| Prototype | Committed to the repo and published as a private page. |
| Approval scope | FT-110 approved and ordered #17; the other Milestone A stories stay Draft until this contract is reviewed. |

## 2. Entry points

All of these open the **same editor** (one state machine, FT-114):

| Entry point | Where | Editor opens with |
| --- | --- | --- |
| **Connect to…** | Toolbar and selected-person panel/sheet | The source; then choose the second person on the tree or by search |
| Connection **handle ●** (pointer devices) | On the selected card | Drag onto a person: both people. Drag onto a couple's dot: *Add a child to that family*. Drag onto empty canvas: a menu *New person as [name]'s Partner / Child / Parent* |
| Handle click or Enter | Same | Same as Connect to… (the non-drag path) |
| **Add partner / Add parent / Add child / Add sibling** | Selected-person panel (tree) and person page | The source and the relationship category; the second person still to choose |
| **Add a child** | Family details | The family preselected |
| Select an existing line or dot | Tree | Family or child-link details (FT-120), not the editor |

Dragging is never required: every drag has a tap/click and keyboard equivalent.
One-finger scroll and two-finger zoom stay navigation gestures on touch devices.

## 3. The editor

Fields appear only for the chosen category. The second person is filled by **Pick on
tree**, **Search the tree…** (includes people not on the current view) or **New
person…** (the existing duplicate check runs while typing).

### 3.1 Explicit direction

For two people chosen by Connect or drag, the first question is always:

> How are **Ana** and **Sofía** related?
> ○ Partners · ○ **Ana** is a parent of **Sofía** · ○ **Sofía** is a parent of **Ana**

Nothing is preselected. Drag direction, screen position, age, name and sex never
decide parenthood. The shortcuts already name the direction (*Add parent* means the
chosen person is the parent).

### 3.2 Partnership

| Field | EN | ES | Rules |
| --- | --- | --- | --- |
| Type (required) | Relationship: Marriage / Partnership / Unknown | Relación: Matrimonio / Pareja / Desconocida | No default |
| Start date | Start date | Fecha de inicio | Optional; exact or approximate (`1998`, `abt 1890`, `12 Mar 2004`; since FT-140 stored as ISO 8601 / EDTF, and FT-131 adds the date input) parsed by `:core` |
| Ended (required) | Has this relationship ended? Not ended, or not known / Ended | ¿Ha terminado esta relación? No ha terminado o no se sabe / Terminó | No default when creating. When editing: *Ended* if the record has an end date **or** an end reason |
| End date | End date | Fecha de fin | Shown when *Ended*; optional ("Leave the date empty if it isn't known.") |
| How it ended | How it ended: Unknown / Divorce / Separation / Death of a partner | Cómo terminó: Desconocido / Divorcio / Separación / Fallecimiento | Shown when *Ended*, with or without a date; default *Unknown* |

Stored as: ended = an end date or an end reason is present. *Ended* with nothing else
filled saves the reason **Unknown**, so no date is invented. Clearing the end date
keeps *Ended* and the reason. Choosing *Not ended* on a record that had an end says
"Saving removes the end date and how it ended." before Save, and then clears both. A
record migrated as a date-less divorce shows *Ended · Divorce* with an empty date and
reads "1993–?" on the tree.

If the couple already has partnerships, the editor lists them ("Ana and Luis already
have: Marriage · 1998–2012. Saving adds another partnership.") with a way to open
them. Repeated partnerships stay separate records.

### 3.3 Parenthood

| Field | Rules |
| --- | --- |
| Child and parent | Named from the direction question or the shortcut |
| Other parent (required choice) | Listed first: the parent's existing partners, each with type and dates. Then **Someone else…** (search), **Pick on tree**, **New person…**, and **Unspecified** ("Only Ana is known"). Unspecified never creates a placeholder person. |
| Which family? | Asked only when the chosen pair has several families; never picked silently |
| New family note | When the pair has no family yet: "A new family will be recorded for Ana and Pedro. Its relationship type stays unknown until you add it." No marriage is inferred from parenthood. |
| Relationship to this family (required) | Biological / Adopted / Step / Foster, no default; "Applies to both parents in this family." (Milestone B: one per parent) |

A child can belong to several families (birth, adoptive, foster); the editor never
merges them.

### 3.4 Sibling shortcut

*Add sibling* is not a relationship type; it records a parent/family link.

1. "Which parents do **Sofía** and **Diego** share?" ○ Both parents · ○ One parent (half-siblings). No default.
2. **Both:** the sibling's family (asked when there are several).
3. **One:** the shared parent (from the sibling's parents), then the other parent with
   the same chooser as 3.3 (a different person, a new person, or Unspecified). The
   pair's existing family is reused, or a new one is recorded. Choosing the sibling's
   own other parent says "That is Sofía's own family, so they are full siblings."
4. A sibling with no recorded parents: "Sofía has no recorded parents yet. Add a
   parent for Sofía first." with **Add parent**.

Example: Sofía is a child of Ana + Luis; her half-brother Diego born to Ana + Pedro is
linked to Ana + Pedro (or Ana alone when Unspecified), never to Ana + Luis.

### 3.5 Validation (shared `:core` rules)

| Rule | Behaviour | Message (EN) |
| --- | --- | --- |
| Same person twice | Blocks Save | Choose two different people. |
| Same person in both parent slots | Blocks Save, whatever the entry point (direct, from a family, *Add sibling*) | Ana is already chosen as a parent. |
| Cycle | Blocks Save | Ana can't be Sofía's child: Ana is already Sofía's parent or ancestor. |
| Duplicate child link | Blocks Save, offers **View relationship** | Sofía is already a child of this family. |
| More than two biological parents across the child's families | Warns; Save needs **This is correct**. Applies to new links **and** to changing an existing link's relationship, computed on the graph after the change and counting distinct people | Sofía would have more than two biological parents. |

Choosers prevent most of these up front: search, *Pick on tree*, the partner list and
duplicate suggestions never offer someone already in the draft (the starting person,
the chosen parent, the child, the other parent, or a family's partners). Tapping such a
person on the tree says "Choose two different people." and keeps choosing. The
`resolve` checks above still apply as a safety net.
| Missing required choice | Save stays focusable (`aria-disabled`); pressing it marks the missing choices | Complete the marked choices to save. |

### 3.6 Preview and save states

- **Preview:** a dashed line on the tree (not stored) and a plain summary before Save,
  e.g. "You are saving: Diego as the biological child of a new family of Ana and Pedro."
- **Applied:** the editor closes, the new family is selected, the tree keeps its
  scroll position, "Saved." is announced.
- **Submitted for approval** (single-operation proposal): "Submitted for approval. It
  appears on the tree after the branch owner approves it." Nothing is drawn as saved.
- **Refused (needs approval and a new family, until FT-122):** "This needs a new family
  and an approval, which can't be sent together yet. Ask the tree owner to record the
  family first. Nothing was saved."
- **Offline:** Save explains "You're offline. Saving needs a connection; this draft
  stays here until you close it." with **Try again**. Nothing is queued or sent on
  reconnect.
- **Conflict (`409`):** "Someone changed this family while you were editing. Your
  choices are kept." with **Load the latest and review**.
- **Person created inside the flow** is a separate, immediate write: "Pedro was added to
  the tree. Creating the person saves them now. Cancelling the relationship keeps
  them in the tree."
- **Every write follows the same rules**, checked with the current connection and
  access at the moment it is sent: saving a relationship, creating a person inside the
  flow, and both removals. Offline, creating a person says "You're offline. Creating a
  person needs a connection; what you typed stays here." and a removal keeps its
  confirmation open with "You're offline. Removing needs a connection." Losing edit
  access closes any open editor or confirmation; nothing writes after it. The server
  remains the authority; these rules keep the app from offering what it can't do.

### 3.7 What is sent (FT-113, as built)

Every create carries a `requestId` made once per confirmation and reused on retries.
A link or relation change, or a change of a family's partners, that gives a child more
than two biological parents is a `409` (`TOO_MANY_BIOLOGICAL_PARENTS`) until resent with `confirmBiologicalParents: true`
(the editor's **This is correct**). Errors the editor explains carry a `code`
(`ApiErrorCodes`).

| Save | Request |
| --- | --- |
| Partnership | `POST /trees/{t}/unions` `{partner1Id, partner2Id, type, startDate, endDate, endReason, requestId}` |
| Child to an existing family | `POST /trees/{t}/unions/{u}/children` `{childId, relation, requestId, confirmBiologicalParents}` |
| Child with a new family | `POST /trees/{t}/unions/with-child` `{partner1Id, partner2Id?, type: UNKNOWN, childId, relation, requestId, confirmBiologicalParents}` (one transaction; `403` `NEEDS_APPROVAL_COMBINED` when it would need approval) |
| Edit partnership | `PUT /trees/{t}/unions/{u}` with `version` in the body (existing route, plus `endReason`) |
| Change child's relationship | `PUT …/unions/{u}/children/{child}` (existing route, plus `confirmBiologicalParents`) |
| Remove a child from a family / a partnership | existing `DELETE` routes with `version` |

### 3.8 The editor as built (FT-114)

- Entry points built: *Connect to…* (toolbar, from the selected person, and the
  selected-person panel), *Add partner / Add parent / Add child / Add sibling* (the
  selected-person panel or sheet, and the person page's family card). The old *Link
  child* form is gone (user decision). Handles and family details are FT-116–FT-118 and
  FT-120; drops and the dashed preview are FT-115 (§3.9).
- The second person is chosen inside the editor (search, *Pick on tree* on the tree
  screen only, or *New person…*); the direction question follows once both people are
  known. A *Swap* action exchanges parent and child for the shortcuts.
- The editor also edits a partnership (type, dates, ending) and a child's relationship
  to a family; FT-120 adds the buttons that open those edits (user decision).
- *New person…* checks for duplicates while typing against the people the user can see
  (`:core` duplicate scorer) and offers to use one of them; the server's suggestions
  after saving are listed in the editor (user decision).
- It is one pane over the tree screen or person page on every platform for now; the
  anchored popover, phone sheets, browser Back and Escape are FT-116–FT-118. Android Back
  and the iOS edge swipe already unwind §6's order through `closeTopPane`.
- Implementation: `app/shared` `state/RelationshipEditor.kt` (rules),
  `FamilyTreeController` (I/O), `ui/RelationshipEditorView.kt`; `:core`
  `relationships/FamilyChoices`.

### 3.9 Family targets, drops and previews as built (FT-115)

- Every drawn family keeps its record (`TreeLayout.families`): the couple's dot (the
  middle of the partner line, or below a single parent's card), its lines, and one
  child's line per child with that child's own relation.
- A tap, a focus or a drop resolves through one hit index in layout units, so it holds
  after zoom and scrolling: targets are 24 dp on screen at any zoom; a card wins over a
  dot, a dot over a child's line, a child's line over the family's other lines; when
  targets of the same kind overlap (a repeated partnership, a child's two families) the
  tree asks "Which one did you mean?" instead of guessing.
- Selecting a dot or a line only highlights it, with a thicker line and a ring on the dot
  (user decision; FT-120 adds the details). Back clears it before the selected person.
  Screen readers hear "Family of Ana and Luis: Marriage · 1998–2012" and "Sofía:
  Adopted, family of Ana and Luis"; each child's line names its own relation.
- Drops (the gesture itself is FT-116–FT-118; user decision): on a person, *Connect to…*
  with both people; on a couple's dot or a family line, *Add a child to the family of Ana
  and Luis* with the dropped person as the child and the family preselected; on empty
  canvas, *New person as [name]'s partner / child / parent*, then the editor's short
  person form with its duplicate check, then the editor with both people (user
  decision). Discarding afterwards says the new person stays in the tree.
- While picking the other parent on the tree, tapping one of the parent's families fills
  the other parent and the family together.
- The preview (§3.6) is drawn dashed with a "Draft" tag once both people are known and
  nothing blocks Save; edits of saved records and refused drafts draw nothing, and queued
  or rejected saves are never drawn as applied. Someone outside the current view is not
  drawn; the editor names them and the view doesn't change. On wider screens the editor
  sits where the selected-person panel was, so the tree and preview stay visible; on
  phones it is a full pane for now (sheets: FT-117/FT-118).
- After a save the zoom and scroll stay, the new family is selected, and the tree scrolls
  only if it is off screen (user decision).

### 3.10 Web connection and navigation as built (FT-116)

- **Where the editor opens (user decision, 2026-12-03):** on wider web windows it stays in
  the side panel's place next to the tree (§3.9), not an anchored popover: it never clips
  at any zoom or window size and keeps the dashed preview in sight. On phone widths it is
  a full-height pane (§5).
- **Connection handle:** on wider layouts, for editors, a round **+** handle sits on the
  top-right corner of the selected, hovered or keyboard-focused card (never on a private
  placeholder, never while a flow is open). It is a named button ("Connect Ana to someone:
  drag to a person or a family, or press to choose"), next in the tab order after its card:
  pressing it opens *Connect to…* from that person. Dragging it draws a dashed line to the
  pointer, outlines the person or family under it and shows "Drop on a person or a family
  to connect, or on empty space to add a new person."; releasing resolves through the hit
  index (§3.9 drops; overlapping targets ask "Which one?"); releasing on the same person
  does nothing. Scrolling, zoom and card selection are unchanged; phones keep the tap path.
- **Browser Back and Forward (user decision: Back deselects too, as §6):** while anything
  is open or selected on the screen shown, the browser's current entry is a marked copy of
  the route (`…?open=1`) added on top of the plain one. Browser Back removes it and closes
  one thing (§6 order); if something is still open (the discard question, the selected
  person) a marked entry is added again, so the next Back closes the next thing, and with
  nothing open Back leaves the screen. Closing on screen removes the entry, so Back never
  needs an extra press. Forward to a marked entry reopens nothing (it is only unmarked), and
  a reload of a marked address opens nothing: no save is ever replayed. The apps keep their
  own Back (`closeTopPane`) and add no entries.
- **Escape** unwinds exactly like Back and never leaves the screen.
- **Unsaved draft:** while the draft has changes, reloading or closing the tab shows the
  browser's own "Leave site?" prompt (user decision); signing out never asks. The draft is
  still never stored or restored.
- **Focus:** when the editor or the drop menu closes, the keyboard focus returns to the card
  the flow started from.
- **Screen readers on the web:** Compose 1.12 mirrors names, roles and click actions into
  the page, but not live regions, so prompts, errors and results are also written to a
  hidden polite `aria-live` element.

### 3.11 Phones and Android as built (FT-117)

- **Phone sheet (user decision, 2026-12-03):** below 600 dp the editor is a bottom sheet over
  the tree or the person page (shared code, so iPhone and phone-width web too). It opens half
  way, keeping the tree and the dashed preview in sight, and expands to full height for search
  and a new person; it pads for the keyboard. Back, a swipe down and the scrim all unwind as
  §6: a nested view returns to the form, an unchanged draft closes, and a changed draft brings
  the sheet back up with the discard question; *Keep editing* returns the complete draft.
  While picking on the tree the sheet gives way to the banner.
- **Source identified:** the pick-on-tree banner names whose relationship it is ("Connecting
  Sofía: tap a person on the tree to choose them."; for a child's other parent, "Choosing
  Sofía's other parent: …"), with **Cancel** on the banner.
- **Android Back:** the activity handles Back only while something is open (the editor, a
  search, a confirmation, a pane, a selection) or an earlier route exists; otherwise the
  system's predictive Back (the back-to-home preview, target SDK 37) leaves the app.
- **Touch targets:** the connection handle (wider layouts, tablets included) has a 48 dp
  touch area around its 28 dp circle; drags start only from it, so one-finger scrolling and
  pinch zoom never connect anyone.
- **Rotation and process death:** the draft lives in the controller the ViewModel keeps, so it
  survives rotation and resizing and a save in flight is never sent twice; a recreated
  process starts without it and never sends it.

## 4. Inspect, edit, remove (FT-120)

Selecting a couple's dot or line opens **family details**: partners, type, dates and
end reason, children with their relationship, and **Edit partnership**, **Add a
child**, **Remove partnership**; each child has **Change** and **Remove from
family**. Selecting a child's line opens the same details with that child marked.
Non-biological child lines are dashed and labelled (not colour alone).

- **Remove from family:** "Remove Sofía from Ana and Luis's family? Sofía stays in the
  tree; only this link is removed."
- **Remove partnership** with children: blocked. "This family still has children:
  Sofía. Remove them from the family first, or keep it." Nothing cascades.
- No removal deletes a person. Viewers see the details read-only.
- Removals follow §3.6: offline keeps the confirmation and changes nothing; losing edit
  access while a confirmation is open closes it.
- Changing a child's relationship runs the same validation as creating it (§3.5),
  including the biological-parent warning.
- Partners stay fixed in Milestone A (user decision, 2026-12-03): **Edit partnership**
  changes type, dates and ending only, so no child is ever moved to another adult. A
  wrong partner is corrected by removing the children, removing the partnership and
  creating the right one.
- Without a line: the selected-person panel and the person page list each family with
  **Details**. Actions touching a person hidden from the viewer aren't offered.

## 5. Presentation by surface

| Surface | Start | Editor | Notes |
| --- | --- | --- | --- |
| Web, desktop | Handle drag, Connect to…, keyboard | In the side panel's place next to the tree (FT-116 user decision; the anchored popover was dropped) | Escape and browser Back unwind (§6, §3.10) |
| Tablet | Tap path; handle drag with a pointer | Centered dialog, family still visible | Same unwinding |
| Android phone | Tap path | Bottom sheet; search and new person full height (FT-117, §3.11) | System and predictive Back unwind |
| iPhone | Tap path | Sheet; search and new person full height | Swipe-down closes only the sheet; edge-swipe follows Back |
| Web on a phone | Tap path | Sheet like the native phones | Browser Back unwinds; no native gestures assumed |

## 6. Back, Cancel and dismissal (state transitions)

One unwinding order on every platform. "Back" is the browser Back button, Android
system or predictive Back, the iOS edge swipe, the in-editor ← button, and Escape.

| Current state | Back / Escape / edge swipe | Swipe sheet down (iOS) | Cancel / ✕ / scrim |
| --- | --- | --- | --- |
| Drop-on-empty menu open | Close the menu | Close the menu | Close the menu |
| Discard confirmation showing | Keep editing (draft intact) | Keep editing | — |
| Editor: search or new-person view | Return to the editor, draft intact | Same | — (← returns) |
| Editor, unchanged | Close; if it came from choosing the second person, return to choosing | Close | Close the whole flow, select the source |
| Editor, changed | Ask "Discard this relationship? Nothing has been saved." | Same question | Same question |
| Family details confirmation | Close the confirmation | Close | Close |
| Choosing the second person (banner) | Cancel choosing (back into the editor if it was opened from there) | — | Banner **Cancel** does the same |
| Something selected | Deselect | Nothing (never navigates the tree) | — |
| Nothing open | Escape: nothing. Back: leave the tree (normal app navigation) | Nothing | — |

- After a confirmed discard from Back, the flow returns to choosing the second person
  when the editor came from there; from Cancel it leaves the flow.
- Saving never happens on Back, Forward, swipe, reload, window close or app stop.
  Browser Forward never replays a save.
- Drafts live in memory for the session: they survive rotation and resizing, are
  dropped on sign-out, tree change or session end, and are never written to storage.
  Web may warn on reload; process death may lose a draft and never submits it.
- Focus returns to the card that started the flow; screen readers hear the target
  prompt, errors and the applied/queued result through a live region.

## 7. Walkthrough scenarios (FT-121 release checks)

The prototype lists the same scenarios with steps. Reset the tree between them.

| # | Scenario | Expected result |
| --- | --- | --- |
| S1 | Partnership with dates, no child (Carlos + Elena, found by search) | Partnership saved; no child needed |
| S2 | Biological child of two parents (Ana + Luis, new person Mateo) | Mateo in Ana and Luis's family; Luis listed first as Ana's partner |
| S3 | One known parent (Pedro, Unspecified) | One-parent family; no invented person |
| S4 | Adoptive family alongside the birth family (Sofía + Elena) | Two families for Sofía; adoptive link dashed and labelled; no biological-parent warning |
| S5 | Foster family | Foster link dashed and labelled |
| S6 | Repeated partnership (Ana + Luis again, 2015) | Existing partnership listed; second family saved; a child then asks *Which family?* |
| S7 | Person off this view (Tomás as Luis's parent) | Found by search, brought onto the tree |
| S8 | Create a missing person; duplicate check ("Ped…") | Pedro Gómez suggested; the draft survives search and new-person views |
| S9 | Full sibling (Inés, Both parents) | Joins Ana and Luis's family |
| S10 | Half-sibling (Diego: One parent, Ana; other parent Pedro) | New Ana + Pedro family, not Ana + Luis |
| S11 | Both drag directions | Same named direction question both times |
| S12 | Drop on a couple's dot | *Add a child to Ana and Luis's family*, family preselected |
| S13 | Drop on empty canvas | New person, then the editor with both people filled |
| S14 | Duplicate connection | Refused with *View relationship* |
| S15 | Cycle | Refused |
| S16 | Contributor outside the branch | Partnership: *Submitted for approval*, not drawn. Child with a new family: refused clearly |
| S17 | Offline | Draft kept; *Try again* saves once online; nothing sent automatically |
| S18 | Dirty dismissal and nested return | Discard question on Back/Escape/swipe; search Back keeps the draft |
| S19 | Inspect, edit and remove | Edit how it ended; removing a partnership with children blocked; removing a child names the consequence; no person deleted. Offline removal keeps the confirmation and changes nothing; switching to Viewer closes it |
| S20 | Viewer | Read-only details; no edit actions or handles |
| S21 | Conflict | Draft kept; *Load the latest and review* |
| S22 | A known ending with an unknown date (Luis + Rosa, migrated divorce without a date) | *Ended · Divorce* shown with an empty date; clearing Ana and Luis's end date keeps the divorce; *Ended* with nothing filled saves reason Unknown |

Also checked against the prototype's logic (no scenario of their own): the same adult
in both parent slots is refused (direct and half-sibling); choosers leave out people
already chosen; offline person creation changes nothing; changing an adoptive link to
biological warns for a third biological parent.

Milestone B adds: mixed parent types (biological to Ana, step to Luis), any needed
test-data reset/discard procedure, and editing one parent's type without changing
the other's. The user confirmed on 2026-12-04 that existing data is disposable;
legacy-value preservation and a legacy-review workflow are not required.

**Planned correction (FT-147, user decision 2026-12-04):** draw an ended
partnership's connector dotted and a current partnership's connector solid, using
the existing recorded ending status. Divorce followed by remarriage must show
the ended partnership distinctly without changing its children or parentage.
Do not infer an ending from the newest marriage. Keep dotted saved connectors
distinct from the dashed draft preview, including when selected.

## 8. Accessibility checklist (every surface)

- Every action reachable without dragging; handles are buttons (click or Enter = Connect to…).
- Cards, couple dots and child lines are focusable with names such as
  "Ana and Luis's family: Marriage · 1998–2012" and "Sofía: Adopted, Elena's family".
- Required groups are fieldsets with legends; missing choices are marked in text.
- Status (draft, queued, error) never relies on colour alone.
- Live region announcements for target prompts, errors and results.
- English and Spanish labels, without truncating the direction sentences.

## 9. Follow-ups for the dependent stories

1. **Partner vocabulary migration.** Types Marriage / Partnership / Unknown plus a
   nullable `end_reason` (UNKNOWN, DIVORCE, SEPARATION, DEATH). Existing `DIVORCED`
   becomes Marriage + `end_reason = DIVORCE`, keeping `end_date` exactly as stored
   (often none); `MARRIED`/`PARTNERS`/`UNKNOWN` map one to one with no reason. "Ended"
   is derived (an end date or an end reason), so no extra column is needed. **Done in
   FT-113** (V13).
2. **Relationship label rename.** "Birth" becomes "Biological" in the UI only;
   the stored `BIRTH` value stays (no migration). **Done in FT-113.**
3. **New family from parenthood** is recorded with type Unknown (FT-113's one-step save;
   today's *Link child* form defaults a new union to Unknown).
4. **Prototype-only simplifications** that implementation must not copy: hand-placed
   card positions (the app keeps automatic layout), every contributor save treated as
   outside the branch, and the simulated conflict.

## 10. A relationship for each parent (FT-111 contract, Milestone B)

User decisions, 2026-12-12 (on top of E11's of 2026-12-04: each child/parent pair has its
own relationship, a blended family never replaces biological parents, and all existing data
is disposable test data). The pure model is in `:core` (`relationships/ParentRelations.kt`,
`RelationshipRules`, `PersonMerge`). FT-112 stores it and switches the API, and FT-142 (built
in the same change, user decision 2026-12-12) the editor and display; the family-level
relation is gone everywhere.

**Model.** `UnionChild` stays the child's membership of a family. The link carries one entry
per recorded parent, `ChildLink.parents`: the parent's person ID and a `ChildRelation`
(`BIRTH` shown as Biological, `ADOPTED`, `STEP`, `FOSTER`). Entries are keyed by person,
never by partner slot, sex, union order or the last edit, so an assertion follows the person
it is about. No columns on `person`.

| Question | Contract |
| --- | --- |
| Not specified | A partner with no entry. It is an explicit choice in the editor, beside the four types and never pre-selected (FT-142). The child still belongs to the family, so ancestors, descendants, sides, branches, home branches and grants are unchanged; that partner is never counted as a biological parent. |
| One known parent | A one-partner family; its children have at most one entry. Nothing invents a second person. |
| Several families | A child may be in any number of families (Sofía: biological to Ana and Pedro in theirs; biological to Ana and step to Luis in Ana and Luis's). Each link has its own entries. |
| Adding a partner | The newcomer starts with no entry for any child (`Family.withPartners`). Nothing is copied from the other parent; someone must choose. |
| Replacing or removing a partner | Refused (`409`, `PARENT_RELATION_RECORDED`) while a child of the family has an entry for the partner who leaves (`RelationshipRules.departingPartnerHasRelations`). A partner whose children's links are all Not specified may leave. Nothing moves to another person or disappears silently; to describe another adult, record another family. |
| Validation | Every entry names a partner of the family, once, with a known relation (`ParentRelations.read`; otherwise `400`, `PARENT_OUTSIDE_FAMILY`, or the usual unknown-value `400`). Self-links, duplicate links and cycles stay membership rules: a step or foster link still makes the child a descendant, so role reversal is refused through any relation. |
| Biological parents | Counted per parent across all the child's families: the distinct people with a `BIRTH` entry, partners of that family only (`biologicalParentsOf`). More than two warns as before (`TOO_MANY_BIOLOGICAL_PARENTS`, resent with `confirmBiologicalParents`), for a new link, a changed entry and a partner change. |
| Versioning, audit and revert | The entries are fields of the child link (user decision): one version, one audit entry per change with the whole link before/after, and a revert restores the whole link. Two people editing Ana's and Luis's entries at once: the second gets the usual stale `409` and reloads. Activity names the changed field as the link's relationships, never values or IDs. |
| Proposals | `UPDATE_CHILD`'s field is `PARENTS` (key `parents`), the link's whole entry list, approved or rejected as one unit (as `UNION_TYPE` carries the type and the ending). Approval replays the same checks, including the outgoing-partner rule. |
| Privacy | Unchanged: entries are shown with the link exactly where today's family-level `relation` is (placeholders keep their links and their union's type). Whether an entry about a hidden parent should be withheld is not decided; FT-112 keeps today's exposure and must not show more. |
| API (from FT-112) | `UnionChildDto`, `AddUnionChildRequest`, `UpdateUnionChildRequest` and `CreateUnionWithChildRequest` replace `relation` with `parents: [ParentRelationDto{parentId, relation}]`, in partner order, Not specified partners left out. Old clients aren't supported (test-data rollout). |
| Merges | Two children of the same family merge when no parent has two different entries (`PersonMerge.childLinksConflict`, else `CHILD_LINK_RELATION_DIFFERS`); the merged link keeps every entry (`mergedChildLink`), since Not specified contradicts nothing. Merging a parent moves their entries to the survivor (`childLinkAfterParentMerge`); both people partners of one family stays `PARTNERS_OF_EACH_OTHER`. |
| Side shortcuts and labels | "Side of [parent]" uses that parent's own entry for its label and order (Biological, Adopted, Step, Foster, then Not specified), still one per parent and never mother or father (FT-142). |
| Duplicate scoring | Unchanged: parents are the partners of the families a person belongs to, whatever the relation. |
| Existing data | Disposable test data. **FT-112 (user decision, 2026-12-12): discard.** V17 deletes every child link, the proposals that create, change or remove one, and the retry records of child-link writes, and advances the graph generation of the trees that had links; people, families and other proposals stay. Nothing is converted. Audit snapshots stay as written: a child-link entry recorded before (a `relation`, no `parents`) is never revertible (`ActivityRules.legacyChildLink`, `UNSUPPORTED`, and a `409` if forced). |
| Storage (FT-112) | `union_child` keeps the membership and its version; `union_child_parent` (tree, union, child, parent, relation) holds one row per recorded parent, deleted and updated with its link (composite foreign key, cascades), the parent a same-tree person (deleting a person a row names is the usual `409` `RECORD_REFERENCED`). The rows change only with their link's version. A merge moves the retired parent's rows to the survivor and gives each changed link a fresh version and its own audit entry, so any request, proposal or revert prepared before the merge is a stale `409` (PR #82 review). Every child-link create and update reads the family's partners under the relationships lock that partner changes hold, and is a `409` if they changed since its branch checks, so no relationship is ever recorded to a partner who has left (PR #82 review). `UpdateUnionRequest.confirmBiologicalParents` stays accepted but has nothing left to confirm: a partner change never adds a biological parent. |
| Editor (FT-142) | One question per parent the viewer can see, "Relationship to Ana", with Biological, Adopted, Step, Foster and Not specified, none pre-selected for a new link; Save is blocked (*Required*) until each is answered, and an answer belongs to its person (choosing another parent asks again). A parent hidden from the viewer is never asked: a new link records nothing to them, an edited link keeps what was recorded (a note says so). The summary names each parent's answer. *Load the latest and review* keeps only the parents whose answer the user changed. The server's `PARENT_OUTSIDE_FAMILY` and `PARENT_RELATION_RECORDED` (the family changed since it was read) offer the same reload. |
| Display (FT-142) | Family details and the *Families* lists write one word when every parent has the same relationship, otherwise each parent's ("Ana: Biological, Luis: Step", "Not specified" where nothing is recorded). The person page labels each parent and child with the relationship between those two people. A child's line is dashed when any parent's recorded relationship isn't biological (a link with only biological or unspecified entries stays solid); its label names the parent when the family's parents differ ("Step (Luis)"). Proposals show each parent's entry. The mobile offline copy of the bundle moved to a new key, so one saved before is never read. |
| GEDCOM (FT-031/FT-032) | GEDCOM's `FAMC.PEDI` is family-level. Export writes `PEDI` (`birth`, `adopted`, `foster`; step has no value and is noted) when both parents' entries agree, otherwise the per-parent `_FREL`/`_MREL` extension tied to the exported `HUSB`/`WIFE` positions, which exist only at the file boundary. Import maps them back; a lone `PEDI` applies to every partner, and unknown values are reported, not guessed. |
