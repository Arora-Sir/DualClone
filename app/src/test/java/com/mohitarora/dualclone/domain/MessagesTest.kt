package com.mohitarora.dualclone.domain

import com.mohitarora.dualclone.R
import com.mohitarora.dualclone.core.common.UiText
import com.mohitarora.dualclone.domain.model.OpResult
import com.mohitarora.dualclone.domain.model.PmErrorCode
import com.mohitarora.dualclone.domain.model.Profile
import com.mohitarora.dualclone.domain.model.ProfileKind
import com.mohitarora.dualclone.ui.viewmodel.BulkKind
import com.mohitarora.dualclone.ui.viewmodel.Messages
import org.junit.Assert.assertEquals
import org.junit.Test

class MessagesTest {

    private fun p(kind: ProfileKind, name: String) = Profile(userId = 10, name = name, kind = kind)

    private fun res(id: Int, vararg args: Any) = UiText.Res(id, args.toList())

    @Test
    fun workProfileIsNeverCalledByItsSystemName() {
        assertEquals(
            res(R.string.msg_cloned, "WhatsApp", res(R.string.profile_kind_work)),
            Messages.cloned("WhatsApp", Messages.profileLabel(p(ProfileKind.WORK, "Island")))
        )
    }

    @Test
    fun labelsMatchTheChipTextPerKind() {
        assertEquals(res(R.string.profile_kind_dual), Messages.profileLabel(p(ProfileKind.DUAL_MESSENGER, "DUAL_APP")))
        assertEquals(res(R.string.profile_kind_work), Messages.profileLabel(p(ProfileKind.WORK, "Island")))
        assertEquals(res(R.string.profile_kind_secure), Messages.profileLabel(p(ProfileKind.SECURE_FOLDER, "Secure Folder")))
        assertEquals(res(R.string.profile_kind_primary), Messages.profileLabel(p(ProfileKind.PRIMARY, "Owner")))
    }

    @Test
    fun otherUserUsesTheUserNameWithAFallback() {
        assertEquals(UiText.Plain("Anu Arora"), Messages.profileLabel(p(ProfileKind.OTHER_USER, "Anu Arora")))
        assertEquals(res(R.string.profile_kind_other), Messages.profileLabel(p(ProfileKind.OTHER_USER, "  ")))
    }

    @Test
    fun failureNamesTheActionAndTheReason() {
        assertEquals(
            res(R.string.msg_action_failed, res(R.string.msg_action_removing, "WhatsApp"), res(R.string.pm_error_timeout)),
            Messages.failure(Messages.removingAction("WhatsApp"), OpResult.Failure(PmErrorCode.TIMEOUT, ""))
        )
    }

    @Test
    fun bulkSummaryCountsSuccessesAndPluralisesOnTheTotal() {
        val items = listOf("a" to OpResult.Success(verified = true), "b" to OpResult.ShizukuUnavailable)
        assertEquals(
            UiText.Plural(R.plurals.msg_bulk_removed, 2, listOf(1, 2)),
            Messages.bulkSummary(BulkKind.REMOVE, items)
        )
    }
}
