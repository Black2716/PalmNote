# Bill Detail Date Sorting and Account Filter Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Sort bill details by transaction date and let users filter bills by wallet/account in Advanced Filter.

**Architecture:** Sort bill details only by the transaction date field, then group the sorted list by local display date so day groups and rows follow transaction time. Extend the existing `BillFilter` with an optional wallet ID and apply it consistently to ordinary and searched results; account-filtered results include account-linked expenses and income, not transfers.

**Tech Stack:** Kotlin, Jetpack Compose, StateFlow, Room-backed bill models, JUnit.

**Spec:** User request on 2026-12-14: “账单明细排序能否按照日期排序，高级筛选能否加入账户筛选”, clarified as transaction date only (not created/updated time) and account filtering for account-specific income/expense records, excluding transfers.

## Global Constraints

- 回复简体中文；代码、命令、报错保持原文。
- 不主动 `git commit` / `push`。
- 同一时间只运行一个 Gradle。
- Preserve unrelated staged, unstaged, and untracked work in the existing dirty worktree.

## Review Focus

- Entries created/updated in a different order still sort only by `Bill.date`; equal dates retain stable input order without using creation/update time as a criterion.
- Selecting a wallet matches its income/expense records; transfer rows are excluded even when their source or destination matches.
- No selected wallet means all accounts, including bills with a null wallet, remain eligible.
- Account filtering composes with month/book scope, type/category/amount filters, and global search rather than being bypassed for search results.
- Clearing and process-restoring filters must clear/restore the wallet ID; an empty wallet list must leave “all accounts” usable.

---

## Task 1: Sort Bill Details by Transaction Date

**Files:**
- Create: `app/src/main/java/com/palmnote/ui/bills/BillDetailOrdering.kt`
- Modify: `app/src/main/java/com/palmnote/ui/bills/BillScreen.kt`
- Test: `app/src/test/java/com/palmnote/ui/bills/BillDetailOrderingTest.kt`

**Interfaces:**
- Produces `internal fun sortBillDetails(bills: List<Bill>): List<Bill>`.
- Sort order: `Bill.date DESC` only; equal dates retain stable input order.
- The main integrator owns `BillScreen.kt`; keep the sort helper and its test in a disjoint write scope for parallel work.

- [ ] **Step 1: Write failing ordering tests** asserting later transaction dates precede earlier dates even when `createdAt` points the other way, and equal dates retain input order.
- [ ] **Step 2: Run the ordering test** with `:app:testDebugUnitTest --tests com.palmnote.ui.bills.BillDetailOrderingTest`; confirm the expected failure before implementation.
- [ ] **Step 3: Implement `sortBillDetails`** using the specified comparator.
- [ ] **Step 4: Integrate sorting before date grouping in `BillScreen.kt`** and remove the per-day `createdAt`-only re-sort so each group inherits the transaction-date order.
- [ ] **Step 5: Re-run the ordering test** and confirm it passes.

## Task 2: Add Account Selection to Advanced Filter

**Files:**
- Modify: `app/src/main/java/com/palmnote/ui/bills/BillFilterSheet.kt`
- Modify: `app/src/main/java/com/palmnote/ui/bills/BillViewModel.kt`
- Modify: `app/src/main/java/com/palmnote/ui/bills/BillScreen.kt` (main integrator only; do not edit in the filter worker)
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values-zh/strings.xml`
- Modify: `app/src/main/res/values-en/strings.xml`
- Test: `app/src/test/java/com/palmnote/ui/bills/BillFilterTest.kt`
- Test: `app/src/test/java/com/palmnote/ui/bills/BillFilterSheetTest.kt`
- Test: `app/src/test/java/com/palmnote/ui/bills/BillViewModelTest.kt`

**Interfaces:**
- Add `walletId: Long? = null` to `BillFilter`; null represents all accounts.
- Pass wallet IDs and display names from `BillState.wallets` into `BillFilterSheet`.
- Include the account selection in filter activity, filtering, clear behavior, and `SavedStateHandle` persistence.
- For a selected account, include matching `EXPENSE` and `INCOME` bills by `Bill.walletId`; do not include `TRANSFER` bills.

- [x] **Step 1: Write failing filter tests** for matching expense/income accounts, unrelated accounts, transfer exclusion, and null meaning all accounts.
- [x] **Step 2: Run `BillFilterTest`** and confirm the expected failure.
- [x] **Step 3: Extend `BillFilter` and the ViewModel** to apply the account predicate to searched and non-searched results, include it in active-filter state, and save/restore its ID.
- [x] **Step 4: Add a single-select account control to `BillFilterSheet`** with an all-accounts choice; wire wallet options and the active-filter indicator through `BillScreen.kt`.
- [x] **Step 5: Add localized labels** for account selection and all accounts to the default, Chinese, and English string resources.
- [x] **Step 6: Test filter rendering with no wallets** in `BillFilterSheetTest`; the all-accounts option must remain selectable.
- [x] **Step 7: Test filter clearing, SavedStateHandle restoration, and account filtering on search results** in `BillViewModelTest`.
- [x] **Step 8: Run the focused test classes** and the resource parity test; confirm all pass.

## Final Verification

- [x] Run one Gradle command at a time: `:app:testDebugUnitTest` for `BillDetailOrderingTest`, `BillFilterTest`, `BillFilterSheetTest`, `BillViewModelTest`, and `PluralResourcesTest`, with `--no-daemon --no-configuration-cache`.
- [x] Run `git diff --check` and review the task-owned diffs. Commit/push authorization was given separately after this plan was written.

## Implementation status (2026-12-15)

- Sorting uses the bill's transaction date, not its creation or update time.
- Account filtering applies to income and expenses for the selected wallet and excludes transfers.
- Unit/regression tests and the repository's required Gradle checks passed.
- [ ] Signed release upgrade regression remains blocked: the existing emulator has v1.4.3 signed with a different certificate. The v1.5.2 install was rejected; the existing app and its data were left untouched at the user's request. Complete this check before publishing the Release.
