# Manual Transactions, Wallets & SMS Retry Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let a person log a cash/UPI-Lite expense in three taps, correct a wrong manual entry, reconcile a wallet by its real balance, and re-send failed SMS ingests from Settings.

**Architecture:** Four stages, each one independently shippable. All new network work goes through `TransactionsRepository` (Retrofit `FinosApiService` for authenticated calls, raw OkHttp for the `X-API-Key` SMS endpoint), so ViewModels never touch transport. Pure logic (form validation, reconcile delta, SMS selection) lives in testable Kotlin classes mirroring `HoldingFormState`; Compose screens stay thin.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), Hilt, Retrofit + kotlinx.serialization, DataStore Preferences, OkHttp, JUnit4 unit tests.

**Spec:** The pasted handoff (FinOS backend contract) in the conversation of 2026-12-17. Backend endpoints referenced below are already live; this plan only touches the Android app.

## Global Constraints

- Amounts are always sent **positive** to `POST /v1/transactions`; the direction is the `direction` field (`"debit" | "credit"`), never a sign.
- `txn_date` is `YYYY-MM-DD` (`LocalDate.toString()`); `description` is 1–500 chars after trim.
- Wallet balances are updated **by the backend** on create/delete; the app must not write a wallet valuation itself after a manual transaction.
- Existing tokens only: `FinTheme.colors`, `FinSpacing`, `FinTitleMedium`, `FinBodyLarge`, `FinBodyMedium`, `FinLabelSmall`, `BentoCard`, `FinPillChip`, `FinErrorState`, `ModalBottomSheet`.
- All new money text renders through `FinAmountText` so privacy masking keeps working.
- No new third-party dependencies.
- Unit tests run with `.\gradlew.bat :app:testReleaseUnitTest --tests "com.finsure.mobile.<Class>"`; the release APK is `.\gradlew.bat :app:assembleRelease`.

## Review Constraints (things to decide or check before building)

1. **`ingestApiKey` is not in the app.** The spec's SMS endpoint needs `X-API-Key`, and nothing in this codebase stores one. Stage 4 needs a decision (see Task 4.1) on where it comes from; until then the button is built but disabled with an explanatory line.
2. **`DELETE /v1/transactions/{id}` is scoped to `source == "manual"`.** The UI must only offer delete when `TransactionDto.source == "manual"`; otherwise it is a guaranteed 4xx.
3. **A wallet debit of ₹500 reduces the wallet balance by ₹500.** When reconciling (actual 450 from 2000) the logged delta is −1550 as an expense, so spend analysis and net worth agree.
4. **`counter_account_id` creates a paired transfer leg.** Quick-Add transfer must send exactly one request with `counter_account_id`, never two requests.

## Review Focus

Failure modes the spec implies but does not spell out, most likely first:

1. **Double-submit**: tapping Save twice while the first request is in flight creates two transactions and double-decrements the wallet. Expected: the button disables on first tap.
2. **Zero/negative amount or blank description**: backend rejects with 400; the sheet should catch it locally with the same wording.
3. **Reconcile with no difference** (entered balance equals current): the "log difference" toggle has nothing to log; expected: toggle hidden, and never a ₹0 transaction.
4. **Reconcile upward** (actual balance is *higher* than recorded): the difference is unlogged *income*, so the direction must flip to `credit`, not a negative expense.
5. **Delete an already-deleted / non-manual transaction**: backend 404/403; expected: the row disappears from the list and an error banner explains, no crash.
6. **SMS retry with no permission / no key**: expected: a clear message, no crash.
7. **Transfer with From == To**: expected: blocked locally.

---

## File Structure

| File | Responsibility |
|---|---|
| `data/model/FinosModels.kt` (modify) | `ManualTransactionRequest`, `ManualTransactionMode` |
| `core/network/FinosApiService.kt` (modify) | `createTransaction`, `deleteTransaction` |
| `data/repository/TransactionsRepository.kt` (modify) | `create(...)`, `delete(...)` |
| `feature/transactions/QuickAddState.kt` (create) | Pure form state + validation + request mapping |
| `feature/transactions/QuickAddSheet.kt` (create) | The bottom sheet UI |
| `feature/transactions/TransactionsViewModel.kt` (modify) | submit/delete state and actions |
| `feature/transactions/TransactionsScreen.kt` (modify) | FAB, sheet wiring, per-row delete |
| `feature/dashboard/DashboardScreen.kt` (modify) | FAB + sheet wiring |
| `feature/accounts/ReconcileState.kt` (create) | Pure reconcile-delta logic |
| `feature/accounts/UpdateBalanceSheet.kt` (modify) | "Log difference" toggle |
| `feature/accounts/AccountsViewModel.kt` (modify) | `updateBalance(..., logDifference)` |
| `core/network/SmsIngestClient.kt` (create) | Raw-OkHttp SMS ingest with `X-API-Key` |
| `feature/settings/SettingsViewModel.kt` + `SettingsScreen.kt` (modify) | "Retry last 7 days SMS" button |

---

## Stage 1: Manual transactions API + Quick-Add sheet

### Task 1.1: Request model

**Files:**
- Modify: `app/src/main/java/com/finsure/mobile/data/model/FinosModels.kt`
- Test: `app/src/test/java/com/finsure/mobile/ManualTransactionRequestTest.kt`

**Interfaces:**
- Produces: `ManualTransactionRequest` with `toJsonObject(): JsonObject`-free serialization (kotlinx `@Serializable`).

- [ ] **Step 1: Write the failing test**

```kotlin
class ManualTransactionRequestTest {
    @Test
    fun serializesDirectionAndPositiveAmount() {
        val req = ManualTransactionRequest(
            accountId = "a1",
            txnDate = "2026-12-17",
            amount = 500.0,
            direction = "debit",
            description = "Chai",
            category = "Food & Dining",
        )
        val json = Json.encodeToString(ManualTransactionRequest.serializer(), req)
        assertTrue(json.contains("\"direction\":\"debit\""))
        assertTrue(json.contains("\"amount\""))
        assertFalse(json.contains("\"counter_account_id\"")) // null is omitted
        assertTrue(json.contains("\"txn_type\":\"standard\""))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat :app:testReleaseUnitTest --tests "com.finsure.mobile.ManualTransactionRequestTest"`
Expected: FAIL — unresolved reference `ManualTransactionRequest`.

- [ ] **Step 3: Implement**

In `FinosModels.kt`, next to `UpdateCategoryRequest`:

```kotlin
@Serializable
data class ManualTransactionRequest(
    @SerialName("account_id") val accountId: String,
    @SerialName("txn_date") val txnDate: String,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double,
    val direction: String,
    val description: String,
    val merchant: String? = null,
    val category: String? = null,
    @SerialName("txn_type") val txnType: String = "standard",
    val notes: String? = null,
    @SerialName("counter_account_id") val counterAccountId: String? = null,
)
```

The project's `Json` instance must use `explicitNulls = false` for nulls to be omitted; if it does not, drop the `assertFalse` line to `assertTrue(json.contains("\"counter_account_id\":null"))` instead of changing global JSON settings.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat :app:testReleaseUnitTest --tests "com.finsure.mobile.ManualTransactionRequestTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/finsure/mobile/data/model/FinosModels.kt app/src/test/java/com/finsure/mobile/ManualTransactionRequestTest.kt
git commit -m "feat: manual transaction request model"
```

### Task 1.2: API + repository calls

**Files:**
- Modify: `app/src/main/java/com/finsure/mobile/core/network/FinosApiService.kt`
- Modify: `app/src/main/java/com/finsure/mobile/data/repository/TransactionsRepository.kt`
- Test: `app/src/test/java/com/finsure/mobile/ApiContractTest.kt` (exists)

**Interfaces:**
- Consumes: `ManualTransactionRequest` (Task 1.1).
- Produces: `TransactionsRepository.create(request: ManualTransactionRequest): Result<TransactionDto>` and `TransactionsRepository.delete(id: String): Result<Unit>`.

- [ ] **Step 1: Add endpoints to `FinosApiService`**

```kotlin
@POST("/v1/transactions")
suspend fun createTransaction(@Body request: ManualTransactionRequest): TransactionDto

@DELETE("/v1/transactions/{id}")
suspend fun deleteTransaction(@Path("id") id: String): Response<Unit>
```

(Add the `ManualTransactionRequest` import.)

- [ ] **Step 2: Add repository methods**

```kotlin
suspend fun create(request: ManualTransactionRequest): Result<TransactionDto> = safeApiCall {
    api.createTransaction(request)
}

suspend fun delete(id: String): Result<Unit> = safeApiCall {
    val response = api.deleteTransaction(id)
    if (!response.isSuccessful) throw retrofit2.HttpException(response)
}
```

- [ ] **Step 3: Verify the contract matches the backend paths**

Read `ApiContractTest.kt` first; add, in its existing style, assertions that `POST /v1/transactions` and `DELETE /v1/transactions/{id}` resolve as expected (path and verb), using whatever mechanism the test already uses to inspect the Retrofit interface.

- [ ] **Step 4: Run tests**

Run: `.\gradlew.bat :app:testReleaseUnitTest --tests "com.finsure.mobile.ApiContractTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: create and delete manual transactions via the API"
```

### Task 1.3: Quick-add form state (pure)

**Files:**
- Create: `app/src/main/java/com/finsure/mobile/feature/transactions/QuickAddState.kt`
- Test: `app/src/test/java/com/finsure/mobile/QuickAddStateTest.kt`

**Interfaces:**
- Produces:
  - `enum class QuickAddMode(val label: String) { EXPENSE("Expense"), INCOME("Income"), TRANSFER("Transfer") }`
  - `data class QuickAddAccount(val id: String, val nickname: String, val isWallet: Boolean)`
  - `data class QuickAddState(mode, amountInput, description, category, fromAccountId, toAccountId, availableAccounts)`
  - `fun validate(): String?`
  - `fun toRequest(today: LocalDate = LocalDate.now()): ManualTransactionRequest`

- [ ] **Step 1: Write the failing test**

```kotlin
class QuickAddStateTest {
    private val cash = QuickAddAccount("w-cash", "Cash", isWallet = true)
    private val hdfc = QuickAddAccount("a-hdfc", "HDFC Savings", isWallet = false)

    @Test
    fun expenseIsPositiveDebit() {
        val req = QuickAddState(
            mode = QuickAddMode.EXPENSE,
            amountInput = "250",
            description = "Auto",
            category = "Transport",
            fromAccountId = hdfc.id,
            availableAccounts = listOf(hdfc, cash),
        ).toRequest(LocalDate.of(2026, 12, 17))
        assertEquals(250.0, req.amount, 0.01)
        assertEquals("debit", req.direction)
        assertEquals("standard", req.txnType)
        assertEquals("a-hdfc", req.accountId)
        assertEquals("2026-12-17", req.txnDate)
        assertNull(req.counterAccountId)
    }

    @Test
    fun incomeIsCredit() {
        val state = QuickAddState(
            mode = QuickAddMode.INCOME, amountInput = "1000", description = "Gift",
            fromAccountId = cash.id, availableAccounts = listOf(cash),
        )
        assertEquals("credit", state.toRequest().direction)
    }

    @Test
    fun transferPairsFromAndTo() {
        val req = QuickAddState(
            mode = QuickAddMode.TRANSFER, amountInput = "500", description = "Top up UPI Lite",
            fromAccountId = hdfc.id, toAccountId = cash.id,
            availableAccounts = listOf(hdfc, cash),
        ).toRequest()
        assertEquals("debit", req.direction)
        assertEquals("a-hdfc", req.accountId)
        assertEquals("w-cash", req.counterAccountId)
        assertEquals("transfer", req.txnType)
    }

    @Test
    fun validationCatchesBadInput() {
        assertNotNull(QuickAddState(amountInput = "", description = "x", availableAccounts = listOf(cash)).validate())
        assertNotNull(QuickAddState(amountInput = "0", description = "x", availableAccounts = listOf(cash)).validate())
        assertNotNull(QuickAddState(amountInput = "10", description = "  ", availableAccounts = listOf(cash)).validate())
        assertNotNull(
            QuickAddState(
                mode = QuickAddMode.TRANSFER, amountInput = "10", description = "x",
                fromAccountId = cash.id, toAccountId = cash.id, availableAccounts = listOf(cash),
            ).validate(),
        )
        assertNull(
            QuickAddState(amountInput = "10", description = "x", fromAccountId = cash.id, availableAccounts = listOf(cash)).validate(),
        )
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat :app:testReleaseUnitTest --tests "com.finsure.mobile.QuickAddStateTest"`
Expected: FAIL — unresolved reference `QuickAddState`.

- [ ] **Step 3: Implement `QuickAddState.kt`**

Rules, in `validate()` order: amount parses and `> 0` → `"Enter an amount"`; `description.trim()` non-empty and ≤ 500 → `"Add a short description"` / `"Description is too long"`; `fromAccountId` set → `"Choose an account"`; for `TRANSFER`, `toAccountId` set and `!= fromAccountId` → `"Choose where the money goes"` / `"From and To must differ"`.

`toRequest()`: amount is `amountInput.toDouble()` (always positive); `direction = if (mode == INCOME) "credit" else "debit"`; `txnType = if (mode == TRANSFER) "transfer" else "standard"`; `counterAccountId = if (mode == TRANSFER) toAccountId else null`; `category` trimmed-or-null; `txnDate = today.toString()`.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat :app:testReleaseUnitTest --tests "com.finsure.mobile.QuickAddStateTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: quick-add form state with validation"
```

### Task 1.4: ViewModel submit + sheet UI + FAB

**Files:**
- Modify: `app/src/main/java/com/finsure/mobile/feature/transactions/TransactionsViewModel.kt`
- Create: `app/src/main/java/com/finsure/mobile/feature/transactions/QuickAddSheet.kt`
- Modify: `app/src/main/java/com/finsure/mobile/feature/transactions/TransactionsScreen.kt`
- Modify: `app/src/main/java/com/finsure/mobile/feature/dashboard/DashboardScreen.kt`

**Interfaces:**
- Consumes: `QuickAddState`, `TransactionsRepository.create` (Tasks 1.2–1.3).
- Produces: `TransactionsUiState.isSubmittingManual: Boolean`, `manualAccounts: List<QuickAddAccount>`, `fun submitManual(state: QuickAddState, onDone: () -> Unit)`.

- [ ] **Step 1: Load accounts for the picker**

In `TransactionsViewModel.init`, alongside `loadCategories()`, fetch `holdingsRepository.list()` (inject `HoldingsRepository`) and map each `HoldingDto` to `QuickAddAccount(id, nickname, isWallet = holdingType == "wallet")`, storing in `manualAccounts`. On failure, keep the list empty and set `actionError`.

- [ ] **Step 2: Add submit**

```kotlin
fun submitManual(state: QuickAddState, onDone: () -> Unit) {
    state.validate()?.let { msg -> _uiState.update { it.copy(actionError = msg) }; return }
    if (_uiState.value.isSubmittingManual) return            // Review Focus #1
    _uiState.update { it.copy(isSubmittingManual = true, actionError = null) }
    viewModelScope.launch {
        repository.create(state.toRequest()).fold(
            onSuccess = {
                _uiState.update { s -> s.copy(isSubmittingManual = false) }
                refresh()
                onDone()
            },
            onFailure = { err ->
                _uiState.update { s -> s.copy(isSubmittingManual = false, actionError = err.userMessage()) }
            },
        )
    }
}
```

- [ ] **Step 3: Build `QuickAddSheet`**

`ModalBottomSheet(containerColor = colors.surfacePrimary)` containing: a 3-segment `FinPillChip` mode row (Expense / Income / Transfer); for EXPENSE/INCOME a "From" chip row over `manualAccounts`; for TRANSFER a "From" row and a "To" row; an `OutlinedTextField` amount (`KeyboardType.Decimal`, `label = "Amount (₹)"`) and one for description; a `FlowRow` of category `FinPillChip`s over `allCategories` (hidden in TRANSFER mode); a full-width `Button` "Add expense" / "Add income" / "Move money" that is `enabled = !isSubmittingManual` and shows a `CircularProgressIndicator` while submitting. The sheet holds its own `QuickAddState` in `rememberSaveable`.

- [ ] **Step 4: Wire FABs**

In `TransactionsScreen` and on the Dashboard, add a `FloatingActionButton` pinned above the floating nav (bottom padding 96.dp, end 20.dp, `containerColor = colors.brandPrimary`, `Icons.Rounded.Add`) inside the existing `Box`, toggling `showQuickAdd`. Render `QuickAddSheet` when true, passing `viewModel::submitManual` and hiding on success. The Dashboard needs a `DashboardViewModel.submitManual` that delegates to the same repository call and refreshes the snapshot; if that is more than a small addition, reuse `TransactionsViewModel` via `hiltViewModel()` scoped to the nav graph entry instead of duplicating logic.

- [ ] **Step 5: Build and smoke-test**

Run: `.\gradlew.bat :app:assembleRelease`
Expected: BUILD SUCCESSFUL. Then install and check: add a ₹1 expense to Cash, confirm the Cash card balance drops by ₹1 on Accounts.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: quick-add transaction sheet with FAB"
```

---

## Stage 2: Delete manual transactions

### Task 2.1: Per-row delete

**Files:**
- Modify: `feature/transactions/TransactionDetailSheet.kt`, `feature/transactions/TransactionsScreen.kt`, `feature/transactions/TransactionsViewModel.kt`

**Interfaces:**
- Consumes: `TransactionsRepository.delete` (Task 1.2).
- Produces: `fun deleteManual(id: String)` on the ViewModel; `onDelete: (() -> Unit)?` on `TransactionDetailSheet`.

- [ ] **Step 1: ViewModel action**

```kotlin
fun deleteManual(id: String) {
    _uiState.update { it.copy(savingTxnId = id, actionError = null) }
    viewModelScope.launch {
        repository.delete(id).fold(
            onSuccess = {
                _uiState.update { s ->
                    s.copy(items = s.items.filterNot { it.id == id }, total = (s.total - 1).coerceAtLeast(0), savingTxnId = null)
                }
            },
            onFailure = { err ->
                _uiState.update { s -> s.copy(savingTxnId = null, actionError = err.userMessage()) }
            },
        )
    }
}
```

- [ ] **Step 2: Sheet UI**

In `TransactionDetailSheet`, add `onDelete: (() -> Unit)? = null`. When non-null, render at the bottom an `OutlinedButton` "Delete transaction" (`contentColor = colors.loss`) that first expands to "Delete? This can't be undone" with Confirm / Cancel before calling `onDelete`.

- [ ] **Step 3: Wire it**

In `TransactionsScreen`, pass `onDelete = if (selected?.source == "manual") ({ viewModel.deleteManual(selected.id); selectedId = null }) else null`. (Review constraint #2.)

- [ ] **Step 4: Build**

Run: `.\gradlew.bat :app:assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: delete manual transactions from the detail sheet"
```

---

## Stage 3: Reconcile by balance

### Task 3.1: Pure reconcile logic

**Files:**
- Create: `app/src/main/java/com/finsure/mobile/feature/accounts/ReconcileState.kt`
- Test: `app/src/test/java/com/finsure/mobile/ReconcileStateTest.kt`

**Interfaces:**
- Produces: `data class ReconcileResult(val delta: Double, val direction: String, val description: String)`; `fun reconcile(currentBalance: Double, enteredBalance: Double): ReconcileResult?` (null when the difference is under ₹1).

- [ ] **Step 1: Write the failing test**

```kotlin
class ReconcileStateTest {
    @Test
    fun spendIsDebit() {
        val r = reconcile(currentBalance = 2000.0, enteredBalance = 450.0)!!
        assertEquals(-1550.0, r.delta, 0.01)
        assertEquals("debit", r.direction)
    }

    @Test
    fun surplusIsCredit() {  // Review Focus #4
        val r = reconcile(currentBalance = 500.0, enteredBalance = 800.0)!!
        assertEquals(300.0, r.delta, 0.01)
        assertEquals("credit", r.direction)
    }

    @Test
    fun noDifferenceIsNull() {  // Review Focus #3
        assertNull(reconcile(2000.0, 2000.0))
        assertNull(reconcile(2000.0, 2000.4))   // under ₹1
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat :app:testReleaseUnitTest --tests "com.finsure.mobile.ReconcileStateTest"`
Expected: FAIL

- [ ] **Step 3: Implement**

`delta = enteredBalance - currentBalance`; return null when `abs(delta) < 1.0`; `direction = if (delta < 0) "debit" else "credit"`; `description = if (delta < 0) "Unlogged Cash/UPI Lite Spend" else "Unlogged Cash/UPI Lite Income"`.

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat :app:testReleaseUnitTest --tests "com.finsure.mobile.ReconcileStateTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: reconcile-by-balance delta logic"
```

### Task 3.2: Toggle in the balance sheet

**Files:**
- Modify: `feature/accounts/UpdateBalanceSheet.kt`, `feature/accounts/AccountsViewModel.kt`, `feature/accounts/AccountsScreen.kt`

**Interfaces:**
- Consumes: `reconcile` (Task 3.1), `TransactionsRepository.create` (Task 1.2).
- Produces: `onSave: (value: String, asOfDate: String, logDifference: Boolean) -> Unit`; `AccountsViewModel.updateBalance(id, valueText, asOfDate, logDifference, onSuccess)`.

- [ ] **Step 1: Sheet UI**

In `UpdateBalanceSheet`, only when `holding.holdingType == "wallet"`, show a `Switch` row titled "Log difference as unlogged spend" with a subtitle that previews the exact amount: `"−₹1,550 will be recorded as an expense"` (or `"…income"`), computed with `reconcile(holding.currentBalance ?: 0.0, value.toDoubleOrNull() ?: 0.0)`. Hide the row when `reconcile` returns null. Pass the switch value through `onSave`.

- [ ] **Step 2: ViewModel**

`updateBalance(..., logDifference: Boolean, ...)`: after the valuation succeeds, if `logDifference` and `reconcile(...) != null`, call `transactionsRepository.create(ManualTransactionRequest(accountId = id, txnDate = asOfDate, amount = abs(delta), direction = result.direction, description = result.description, txnType = "standard"))` and surface a notice "Logged ₹X difference to Spend". A failure here must not lose the saved balance: show it as `actionError` and still refresh.

- [ ] **Step 3: Build**

Run: `.\gradlew.bat :app:assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add -A
git commit -m "feat: reconcile wallet balance and log the difference"
```

---

## Stage 4: SMS retry / backfill

### Task 4.1: SMS ingest client (needs an API-key decision)

**Files:**
- Create: `app/src/main/java/com/finsure/mobile/core/network/SmsIngestClient.kt`
- Test: `app/src/test/java/com/finsure/mobile/SmsIngestClientTest.kt`

**Interfaces:**
- Produces: `class SmsIngestClient @Inject constructor(serverUrlProvider, okHttpClient)` with `suspend fun ingest(messages: List<String>, apiKey: String): Result<Int>` posting `{"messages": [...]}` to `POST /v1/ingest/sms` with headers `X-API-Key` and the session `Cookie`.

**Open decision (Review constraint #1):** where does `apiKey` come from? The app currently has no ingest key. Options: (a) a user-pasted key stored in Settings via DataStore, (b) the server returns one from an authenticated endpoint, (c) the endpoint also accepts the session cookie and the key is dropped. Ask the user before implementing; if none is chosen, build the client and Settings row with the button disabled and the line "No ingest key configured."

- [ ] **Step 1: Write the failing test** with `MockWebServer` (already a test dependency), as in `HoldingFormStateTest`'s sibling tests: enqueue a 200, call `ingest(listOf("Rs 500 debited"), "k")`, assert the recorded request path is `/v1/ingest/sms`, has header `X-API-Key: k`, and the body contains the message.
- [ ] **Step 2: Run it** → FAIL (unresolved reference).
- [ ] **Step 3: Implement** with `okHttpClient.newCall(...)`, `toRequestBody("application/json".toMediaType())`, returning `Result.failure` on non-2xx.
- [ ] **Step 4: Run it** → PASS.
- [ ] **Step 5: Commit.**

### Task 4.2: Read recent SMS (Android-only)

**Files:**
- Create: `app/src/main/java/com/finsure/mobile/core/sms/SmsInboxReader.kt`
- Modify: `app/src/main/AndroidManifest.xml` (add `<uses-permission android:name="android.permission.READ_SMS" />`)

**Interfaces:**
- Produces: `fun readRecentInbox(context: Context, days: Int = 7): List<String>`, querying `content://sms/inbox` with `date >= now - days` ordered newest first, returning `body` strings only.

- [ ] **Step 1: Implement** a cursor query (`_id, body, date`) guarded by a permission check returning `emptyList()` when not granted; close the cursor in `use {}`.
- [ ] **Step 2: Runtime permission** at the call site: `rememberLauncherForActivityResult(RequestPermission())` for `READ_SMS` before reading.
- [ ] **Step 3: Build** → `.\gradlew.bat :app:assembleRelease` → BUILD SUCCESSFUL.
- [ ] **Step 4: Commit.**

### Task 4.3: Settings button + per-row retry

**Files:**
- Modify: `feature/settings/SettingsViewModel.kt`, `feature/settings/SettingsScreen.kt`
- Modify: `feature/transactions/TransactionsScreen.kt` (retry on failure rows)

**Interfaces:**
- Produces: `SettingsViewModel.retryRecentSms()` with `isRetryingSms: Boolean` and an SMS result message; `TransactionsViewModel.retryEvent(eventId: String)` calling `POST /v1/ingest/events/{event_id}/retry`.

- [ ] **Step 1: Settings row** in "Connections & Data": a `SettingsNavRow`-style button "Retry last 7 days SMS", subtitle from the last result or "Re-send recent SMS to FinOS"; disabled (with the reason line) when no ingest key is configured.
- [ ] **Step 2:** On tap: request permission → `readRecentInbox(7)` → `SmsIngestClient.ingest(...)` → set feedback "Sent N SMS". Empty inbox → "No SMS in the last 7 days."
- [ ] **Step 3: Per-row retry** in Activity: when a transaction row has a failure marker (add `retryEventId: String? = null` to `TransactionDto` if the backend sends one; otherwise defer this sub-step), show a small "Retry" text button calling `retryEvent`.
- [ ] **Step 4: Build** → BUILD SUCCESSFUL.
- [ ] **Step 5: Commit.**

---

## Self-Review

- **Spec coverage:** Quick-add FAB + 3 modes + wallet chips (Stage 1); delete manual (Stage 2); reconcile toggle (Stage 3); SMS retry (Stage 4, with the open API-key decision surfaced rather than guessed).
- **Type consistency:** `QuickAddAccount`, `QuickAddState`, `ReconcileResult`, `ManualTransactionRequest` names match across tasks.
- **Unresolved inputs:** ingest API key (Task 4.1), per-row retry event id (Task 4.3 Step 3), dashboard FAB ViewModel ownership (Task 1.4 Step 4) are flagged where the spec is silent.
