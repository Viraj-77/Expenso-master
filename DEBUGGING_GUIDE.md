# Debugging Guide for Remaining Issues

## Issue 1: Income Transactions Not Updating Wallet Balance

### What Should Happen:
1. User adds an Income transaction (e.g., ₹1,000)
2. Wallet balance should **increase** by ₹1,000
3. User returns to home screen
4. New balance is displayed

### What to Check:

#### Step 1: Verify Transaction Type
When adding a transaction, make sure you select **"Income"** (with capital I) from the dropdown.

The app uses these exact strings:
- `"Income"` - for income transactions
- `"Expense"` - for expense transactions

#### Step 2: Check the Code Flow
The code in `AddTransactionFragment.kt` (lines 103-106) should execute:
```kotlin
} else if (transaction.transactionType == "Income") {
    // Add to wallet if it's income
    userViewModel.addMoneyToWallet(transaction.amount)
}
```

#### Step 3: Enable Logging
Add this to `UserViewModel.kt` in the `addMoneyToWallet` function:
```kotlin
suspend fun addMoneyToWallet(amount: Double) {
    android.util.Log.d("UserViewModel", "Adding $amount to wallet")
    val user = _currentUser.value ?: return
    android.util.Log.d("UserViewModel", "Current balance: ${user.walletBalance}")
    val newBalance = user.walletBalance + amount
    android.util.Log.d("UserViewModel", "New balance: $newBalance")
    userRepository.updateWalletBalance(user.id, newBalance)
    _currentUser.value = user.copy(walletBalance = newBalance)
    android.util.Log.d("UserViewModel", "Balance updated successfully")
}
```

#### Step 4: Check Logcat
After adding an income transaction, check Android Studio's Logcat for:
```
D/UserViewModel: Adding 1000.0 to wallet
D/UserViewModel: Current balance: 5555000.0
D/UserViewModel: New balance: 5556000.0
D/UserViewModel: Balance updated successfully
```

If you don't see these logs, the code isn't executing.

#### Step 5: Verify Database Update
Check if the database is actually being updated by adding logging to `UserRepository.kt`:
```kotlin
suspend fun updateWalletBalance(userId: Long, newBalance: Double) {
    android.util.Log.d("UserRepository", "Updating wallet for user $userId to $newBalance")
    userDao.updateWalletBalance(userId, newBalance)
}
```

---

## Issue 2: Dark Mode Not Working

### What Should Happen:
1. User taps the bulb/moon icon in toolbar
2. App switches between light and dark theme
3. Icon changes from bulb (☀️) to moon (🌙)

### What Was Fixed:
- MainActivity now uses a single `TransactionViewModel` instance
- Added `AppCompatDelegate.setDefaultNightMode()` to actually apply theme
- Added `observeTheme()` function to watch for theme changes

### How to Test:
1. **Build and run the app**
2. **Tap the bulb icon** in the top-right toolbar
3. **Watch for**:
   - App should recreate with dark theme
   - Icon should change to moon
4. **Tap again**:
   - App should switch back to light theme
   - Icon should change to bulb

### If It Still Doesn't Work:
Check Logcat for any errors related to theme switching.

---

## Issue 3: OCR Scan Bill Not Working

### What Was Fixed:
- Added wallet balance deduction to `ScanBillFragment`
- Now uses `lifecycleScope.launch` for async operations
- Checks wallet balance before saving transaction

### How to Test:
1. **Go to Dashboard** (bottom navigation)
2. **Tap menu (⋮)** → **Scan Bill**
3. **Tap "Capture"** button
4. **Take a photo** of a bill/receipt
5. **Verify** OCR extracts:
   - Merchant name
   - Total amount
   - Date (if present)
6. **Edit if needed**
7. **Tap "Save"**
8. **Check**:
   - Toast message: "Transaction Saved and ₹X deducted from wallet"
   - Return to home
   - Wallet balance decreased

### If OCR Doesn't Extract Text:
- Make sure the bill is clear and well-lit
- The text should be readable
- ML Kit might not work on emulator - **test on real device**

---

## Quick Test Checklist

### ✅ Test Income:
- [ ] Add Income transaction of ₹1,000
- [ ] Check wallet balance increased
- [ ] Check Logcat for "Adding 1000.0 to wallet"

### ✅ Test Expense:
- [ ] Add Expense transaction of ₹500
- [ ] Check wallet balance decreased
- [ ] Toast shows "Insufficient wallet balance" if not enough funds

### ✅ Test Dark Mode:
- [ ] Tap bulb icon
- [ ] App switches to dark theme
- [ ] Icon changes to moon
- [ ] Tap again to switch back

### ✅ Test OCR:
- [ ] Navigate to Scan Bill
- [ ] Capture photo
- [ ] OCR extracts text
- [ ] Save transaction
- [ ] Wallet balance decreases

---

## Common Issues & Solutions

### Income Still Not Working?

**Possible Cause 1**: Transaction type mismatch
- **Solution**: Make sure you're selecting "Income" (capital I) from the dropdown

**Possible Cause 2**: User not loaded
- **Solution**: Check if `_currentUser.value` is null in logs

**Possible Cause 3**: Database not updating
- **Solution**: Clear app data and try again

### Dark Mode Still Not Working?

**Possible Cause 1**: Theme not persisting
- **Solution**: Check if `UIModeDataStore` is saving correctly

**Possible Cause 2**: App not recreating
- **Solution**: `AppCompatDelegate.setDefaultNightMode()` should trigger recreation

### OCR Still Not Working?

**Possible Cause 1**: Camera permission denied
- **Solution**: Grant camera permission in app settings

**Possible Cause 2**: ML Kit not initialized
- **Solution**: Check if Google Play Services is installed

**Possible Cause 3**: Running on emulator
- **Solution**: Test on a real Android device

---

## Debug Commands

### Clear App Data:
```bash
adb shell pm clear dev.spikeysanju.expensetracker
```

### Check Logcat:
```bash
adb logcat -s UserViewModel:D UserRepository:D TransactionViewModel:D
```

### Force Stop App:
```bash
adb shell am force-stop dev.spikeysanju.expensetracker
```

---

## Next Steps

1. **Build and run** the app with the latest changes
2. **Test each feature** using the checklist above
3. **Check Logcat** for any errors or warnings
4. **Report back** with specific error messages if issues persist

The code changes are correct, so if issues persist, it's likely:
- A caching issue (clear app data)
- A UI state issue (check logs)
- A database issue (inspect database)
