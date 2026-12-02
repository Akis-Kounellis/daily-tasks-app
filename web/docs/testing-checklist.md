# Functional testing checklist

Use this list to check both prototypes by hand, for example after a change or before sharing a new link. Run each section on `/ios/` and on `/android/`.

The **Auto** column shows which checks the automated suite (`npm test`, see `tests/run.mjs`) also runs on every push. Checks marked "Manual" have to be done by a person, usually because they need a real device or a screen reader.

Before you start, open the app's menu (**More options**) and choose **Reset demo** so you begin from the sample tasks.

## 1. First visit and sample data

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 1.1 | Open the prototype in a private window | The Welcome screen with Tally appears | Yes |
| 1.2 | Choose **Get Started** | The Today view lists the 8 sample tasks, grouped into Overdue, Today, Upcoming, No date and Completed | Yes |
| 1.3 | Reload the page | Welcome does not appear again | Yes (via Reset test) |
| 1.4 | Check the page loads | No console errors, no requests to other websites | Yes |

## 2. Create a task

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 2.1 | Open the new task button (bottom right), then **Create** (Android) or **Add task** (iOS) with no title | "Enter a title for this task" appears and focus moves to the title field | Yes |
| 2.2 | Type a title and create | The sheet closes, the task appears in the right section, a confirmation appears | Yes |
| 2.3 | Reload | The new task is still there | Yes |
| 2.4 | Choose each due option: Today, Tomorrow, Pick a date, No date | The task lands in Today, Upcoming or No date accordingly | Manual |
| 2.5 | Type in the sheet, then press Escape or tap outside | A "Discard" confirmation appears; choosing to keep editing keeps the text | Yes |
| 2.6 | Android only: drag the sheet's handle down a little, then a long way | A short drag settles back; a long drag (or a quick flick) closes the sheet. Dragging inside the form never closes it. With text typed, the Discard confirmation appears instead | Yes |
| 2.7 | Android only, real phone: open the sheet and type in Notes with the keyboard up | The sheet sits above the keyboard, the field stays visible, and Create can be reached by scrolling | Manual (a shrunken window is tested automatically) |

## 3. Dates

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 3.1 | Open **Pick a date** | The calendar opens on the selected date with focus on it | Yes |
| 3.2 | Move with arrow keys, Page Up / Page Down, Home / End; confirm with Enter. Also hold an arrow key down, then press Enter at once | The focused day moves one day per press, none are lost; the chosen date shows in the sheet | Partly (arrow keys, rapid presses and Enter) |
| 3.3 | Choose a date in the past and confirm | "Choose today or a later date" appears; the task can't be saved | Yes |
| 3.4 | Edit a task that is already overdue | Its existing past date is allowed; other past dates are not | Manual |

## 4. View, edit and complete

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 4.1 | Open a task | The details page shows title, notes, due date, status and created date; focus is on the title | Yes |
| 4.2 | **Edit task**, change the title, **Save** | Details update; the change survives a reload | Yes |
| 4.3 | Tick a task's checkbox in the list | It moves to Completed after a short pause; an **Undo** appears | Yes |
| 4.4 | Choose **Undo** | The task is open again in its original place | Yes |
| 4.5 | **Mark as Complete** / **Reopen Task** on the details page | The button label and Status change, and the change is saved. No Undo toast or snackbar appears, and an Undo still showing from the list closes (UAT C, 2 December 2026) | Yes |
| 4.6 | Complete every task due today | The "All done for today" message with Tally appears | Yes |
| 4.7 | Collapse and expand a section header | The section hides and shows; the header announces its state | Manual |

## 5. Filters

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 5.1 | **Completed** | Only the 2 completed sample tasks | Yes |
| 5.2 | **Active** | Only the 6 open sample tasks | Yes |
| 5.3 | A filter with no matching tasks | A short empty message for that filter (not the first-run empty state). With every task done, Active shows one message only, without the "All done for today" card or a second add button | Partly (Active) |

## 6. Delete

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 6.1 | **Delete task** on the details page | A confirmation dialog appears; Cancel keeps the task | Yes |
| 6.2 | Confirm **Delete** | The task is removed; **Undo** restores it | Yes |
| 6.3 | iOS only: swipe a row left | Delete is revealed; a long swipe deletes; Undo restores | Yes |
| 6.4 | iOS only: swipe an open row a little further, then release | It stays open, aligned with Delete | Yes |
| 6.5 | iOS only: drag a row slowly left, then well past the Delete button, and hold | The red area grows with the drag; "Delete" appears only once the whole word fits, never cut off; no gap, no grey highlight | Yes |
| 6.6 | iOS only: drag back and release, or swipe right on an open row | The row returns to rest | Yes |
| 6.7 | iOS only: full swipe to delete, then Undo | The task returns in place, not shifted | Yes |
| 6.8 | iOS only: drag a row past about 60% of its width and hold | The red area quickly expands across the whole row and "Delete" moves to the left end | Yes |
| 6.9 | iOS only: from 6.8, drag back towards the right and release | The row returns to the finger; releasing opens or closes it, nothing is deleted | Yes |
| 6.10 | iOS only: open a row, then scroll the list | The row closes; scrolling works normally | Yes |
| 6.11 | iOS only: open a row, then tap another row | The open row closes; the tapped row does not open | Yes |
| 6.12 | iOS only: open a row, then tap New Task or a filter | The row closes and the control works in the same tap | Yes (New Task) |
| 6.13 | iOS only: repeat 6.8 and 6.9 with Reduce Motion on | Same states, without the animation | Yes |

## 7. Menu, theme, reset and platform switch

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 7.1 | Open **More options** with the keyboard; use arrow keys and Escape | Focus moves through the items; Escape closes and returns focus to the button | Yes |
| 7.2 | Change the appearance to Dark (iOS: More options > Appearance; Android: the Theme button) | The app switches and stays dark after a reload | Yes |
| 7.3 | **Reset demo**, then confirm | Welcome appears, then the original sample tasks and default settings | Yes |
| 7.4 | Switch to the other platform from the menu | The other prototype opens at its own address | Yes |
| 7.5 | Change data in one prototype | The other prototype's data is unaffected (each keeps its own) | Manual |
| 7.6 | Open the same prototype in two tabs and change a task in one | The other tab updates | Manual |
| 7.7 | Android only: press Back with a dialog, menu, date picker or sheet open, then on a task's details | Back closes the top layer only, then returns to Today; with text typed, the Discard confirmation appears first. Nothing is added to the browser history | Yes (emulated close requests) |
| 7.8 | Android only, real phone: repeat 7.7 with the system Back gesture, then press Back on Today | Same as 7.7; on Today, Back leaves the prototype as usual | Manual |

## 8. States and resilience

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 8.1 | `?state=empty` | The empty state with Tally and a button to add a task | Yes |
| 8.2 | `?state=loading` | Loading state; Tally appears after about one second | Manual |
| 8.3 | `?state=error`, then **Try again** | Error message, then the list loads | Partly (error shown) |
| 8.4 | `?state=error-retry-fails` | Try again fails again with a clear message | Manual |
| 8.5 | `?state=save-error`, create a task | The first save fails with a message and keeps the text; the second succeeds | Manual |
| 8.6 | Block site data in the browser and open the prototype | It works and says changes won't be saved in this browser | Yes |
| 8.7 | Saved data with one or more damaged tasks | The other tasks load; a message says how many were skipped ("1 saved task…", "2 saved tasks…") | Yes |
| 8.8 | Leave the prototype open past midnight | The date, groups and due labels move to the new day without any tap | Yes (emulated clock) |
| 8.9 | Open an address that doesn't exist, such as `/missing` | A "Page not found" page with links to both prototypes (status 404 once deployed) | Partly (page content; the status needs the deployed site) |

## 9. Layout and devices

| # | Check | Expected | Auto |
| --- | --- | --- | --- |
| 9.1 | Desktop window (1440 × 900) | The app sits in a device frame with a short header and platform links | Yes (screenshots) |
| 9.2 | Phone width (390 px) and 320 px | The app fills the screen with no sideways scrolling | Yes |
| 9.3 | Phone in landscape (844 × 390) | Fills the screen, content scrolls, nothing is cut off | Yes |
| 9.3a | Phone width: top controls (More, Back) | At least 8 px from the top edge | Yes |
| 9.4 | Browser zoom at 200% on a laptop | Switches to the full-screen layout, no sideways scrolling | Yes (640 × 400 viewport) |
| 9.5 | Embedded in a Framer page at about 390 × 844 | Fills the embed without the device frame. Android: check Back and the keyboard inside the embed on a real phone (see 2.7 and 7.8) | Manual |
| 9.5a | Android only: scroll the Today list | The large title slides into the top bar and "Today" appears there; progress and filters stay pinned below; scrolling back up restores the large title | Yes |
| 9.6 | Real iPhone (Safari) and real Android phone (Chrome) | Safe areas respected, touch targets comfortable, keyboard doesn't hide the field being typed in | Manual |
| 9.7 | Firefox and Safari on desktop | Same behaviour as Chromium | Manual |
