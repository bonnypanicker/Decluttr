package com.tool.decluttr.presentation.screens.settings

import androidx.annotation.StringRes
import com.tool.decluttr.R
import com.tool.decluttr.domain.repository.DeleteAccountResult

/**
 * Turns an unsuccessful account deletion into one line the user can act on.
 *
 * Kept free of Context so the mapping is unit-tested directly.
 */
internal object AccountDeletionMessages {

    @StringRes
    fun forResult(result: DeleteAccountResult): Int = when (result) {
        DeleteAccountResult.Success -> R.string.settings_delete_account_done
        DeleteAccountResult.WrongAccount -> R.string.settings_delete_account_wrong_account
        DeleteAccountResult.SignInRequired -> R.string.settings_delete_account_sign_in_again
        DeleteAccountResult.AccountMissing -> R.string.settings_delete_account_missing
        DeleteAccountResult.Offline -> R.string.settings_delete_account_offline
        is DeleteAccountResult.Failed -> R.string.settings_delete_account_error
    }
}
