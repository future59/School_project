# UI Wireframes

Element Plus components; layout = left menu + top bar (user + role badge) + content.
Menus are filtered by role.

## Login

```
┌──────────────────────────────────────┐
│   Student Comprehensive Evaluation   │
│   & Conduct Credit Management        │
│                                      │
│      Username  [______________]      │
│      Password  [______________]      │
│      [  Log in  ]                    │
│   (error message area)               │
└──────────────────────────────────────┘
```

## Student home — My Applications

```
┌──────────────────────────────────────────────┐
│ Menu: My Apps | New App | My Score           │  [Name (Student) ▾]
├──────────────────────────────────────────────┤
│ My Applications                    [New App] │
│ Category | Title | Points | Status   | Date  │
│ Volunteer| blood | 2.0    | RETURNED | 12-14 │  ← Edit (only when RETURNED)
│ Award    | ICPC  | 10.0   | PENDING_ | 12-14 │
│                          | FIRST           │
│ Status colors: PENDING=orange, APPROVED=green,
│                REJECTED/RETURNED=red        │
└──────────────────────────────────────────────┘
```

## New / Edit Application (modal or page)

```
┌────────────────────────────────────────┐
│ New Bonus Application                  │
│ Category   [Volunteer Service    ▾]    │
│ Title      [Blood donation        ]    │
│ Points req [2.0                   ]    │
│ Description[................................]│
│ Attachments: [Choose files] (PDF/JPG/PNG, │
│              ≤5 MB, ≤5 files)             │
│ file1.pdf ×  file2.jpg ×                  │
│                        [Submit] [Cancel]  │
└────────────────────────────────────────┘
```

## Class rep — First review queue

```
┌──────────────────────────────────────────────┐
│ Menu: Review | My Apps | My Score            │  [Name (Class Rep) ▾]
├──────────────────────────────────────────────┤
│ Pending first review — my class              │
│ □ ID | Student | Category | Points | When    │
│ □ 12 | Li Hua  | Award     | 10.0   | 12-14  │
│   Row click → detail drawer: description,    │
│   attachment list (download), history,       │
│   [Approve] [Return] [Reject]  + comment box │
└──────────────────────────────────────────────┘
```

## Advisor — Second review queue (batch)

```
┌──────────────────────────────────────────────┐
│ Menu: Review | Scores | Rankings | Export    │  [Name (Advisor) ▾]
├──────────────────────────────────────────────┤
│ Pending second review — my classes           │
│ [✓] 12 | Class A | Li Hua | 10.0 | approved  │
│ [✓] 13 | Class A | Wang W | 4.0  | 1st pass  │
│ [ ] 15 | Class B | Chen J | 6.0  | 1st pass  │
│ [Batch approve selected]   (comment optional)│
│ Detail drawer: attachments + first-review    │
│ history + [Approve] [Return] [Reject]        │
└──────────────────────────────────────────────┘
```

## Admin — Classes

```
┌──────────────────────────────────────────────┐
│ Menu: Majors | Classes | Users | Categories  │  [Name (Admin) ▾]
│              | Terms | Scores | Rankings     │
├──────────────────────────────────────────────┤
│ Classes: filter [Major ▾]        [New Class] │
│ Name | Major | Advisor | Class Rep | Actions │
│ CS-1 | CS    | Prof. Xu| Li Hua    | Edit    │
│ Assign advisor / class rep = pick from user  │
│ dropdowns (filtered by role)                 │
└──────────────────────────────────────────────┘
```

## Rankings (rep / advisor / admin)

```
┌──────────────────────────────────────────────┐
│ Rankings: Class [CS-1 ▾]  Term [2026-2027-1▾]│
│ [Export class sheet (.xlsx)]                 │
│ Rank | Student | Base | Bonus(weighted) | Ded | Total │
│  1   | Wang W  | 85.0 | 9.5             | 2.0 | 92.5  │
│  2   | Li Hua  | 82.0 | 8.0             | 0.0 | 90.0  │
│ Row click → itemized breakdown (per category)│
└──────────────────────────────────────────────┘
```
