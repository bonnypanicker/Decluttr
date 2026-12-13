package com.tool.decluttr.presentation.screens.settings

import com.tool.decluttr.R
import com.tool.decluttr.domain.repository.DeleteAccountResult
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountDeletionMessagesTest {

    @Test
    fun `success is confirmed`() {
        assertEquals(
            R.string.settings_delete_account_done,
            AccountDeletionMessages.forResult(DeleteAccountResult.Success)
        )
    }

    @Test
    fun `a different google account is called out`() {
        assertEquals(
            R.string.settings_delete_account_wrong_account,
            AccountDeletionMessages.forResult(DeleteAccountResult.WrongAccount)
        )
    }

    @Test
    fun `stale sessions ask for a fresh sign in`() {
        assertEquals(
            R.string.settings_delete_account_sign_in_again,
            AccountDeletionMessages.forResult(DeleteAccountResult.SignInRequired)
        )
    }

    @Test
    fun `a missing account says so`() {
        assertEquals(
            R.string.settings_delete_account_missing,
            AccountDeletionMessages.forResult(DeleteAccountResult.AccountMissing)
        )
    }

    @Test
    fun `offline and unknown failures stay actionable`() {
        assertEquals(
            R.string.settings_delete_account_offline,
            AccountDeletionMessages.forResult(DeleteAccountResult.Offline)
        )
        assertEquals(
            R.string.settings_delete_account_error,
            AccountDeletionMessages.forResult(DeleteAccountResult.Failed(IllegalStateException("boom")))
        )
    }
}
