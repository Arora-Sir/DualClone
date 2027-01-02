package com.mohitarora.dualclone.ui.viewmodel

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.mohitarora.dualclone.R
import com.mohitarora.dualclone.core.common.UiText
import com.mohitarora.dualclone.domain.backup.BackupProblem
import com.mohitarora.dualclone.domain.backup.SkipReason
import com.mohitarora.dualclone.domain.model.OpResult
import com.mohitarora.dualclone.domain.model.PmErrorCode
import com.mohitarora.dualclone.domain.model.Profile
import com.mohitarora.dualclone.domain.model.ProfileKind

// NOTE: Every user facing sentence produced by view models is picked in this one file and written in strings.xml.
object Messages {

    private fun res(@StringRes id: Int, vararg args: Any): UiText = UiText.Res(id, args.toList())
    private fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): UiText = UiText.Plural(id, count, args.toList())

    /** Same wording as the profile chips: the kind label, or the user name for another user. */
    fun profileLabel(profile: Profile): UiText = when (profile.kind) {
        ProfileKind.PRIMARY -> res(R.string.profile_kind_primary)
        ProfileKind.DUAL_MESSENGER -> res(R.string.profile_kind_dual)
        ProfileKind.WORK -> res(R.string.profile_kind_work)
        ProfileKind.SECURE_FOLDER -> res(R.string.profile_kind_secure)
        ProfileKind.OTHER_USER -> profile.name.trim().let { if (it.isEmpty()) res(R.string.profile_kind_other) else UiText.Plain(it) }
    }

    fun cloned(appName: String, profileName: UiText) = res(R.string.msg_cloned, appName, profileName)
    fun removed(appName: String) = res(R.string.msg_removed, appName)
    fun removedWithRefresh(appName: String) = res(R.string.msg_removed_refreshed, appName)
    fun refreshLauncherAction() = res(R.string.data_refresh_launcher_title)
    fun profileOwnerProtected() = res(R.string.msg_profile_owner_protected)
    fun systemAppInProfile() = res(R.string.msg_system_app_in_profile)
    fun shizukuNotReady() = res(R.string.msg_shizuku_not_ready)
    fun profileRestricted() = res(R.string.msg_profile_restricted)
    fun profilePaused(profileName: UiText) = res(R.string.banner_paused_body, profileName)
    fun lostClonesRestored(restored: Int, failed: Int, shizukuUnavailable: Boolean): UiText = when {
        shizukuUnavailable -> res(R.string.msg_restore_lost_no_shizuku)
        failed > 0 -> plural(R.plurals.msg_restored_clones_partial, restored, restored, failed)
        else -> plural(R.plurals.msg_restored_clones, restored, restored)
    }

    fun agentSwitched(disabled: Boolean, result: OpResult): UiText = when (result) {
        is OpResult.Success -> res(if (disabled) R.string.msg_agent_off else R.string.msg_agent_on)
        else -> failure(res(R.string.msg_action_switch_agent), result)
    }

    fun launcherRefreshed() = res(R.string.msg_launcher_restarted)
    fun launcherRefreshUnavailable() = res(R.string.msg_launcher_missing)
    fun launcherRefreshFailed() = res(R.string.msg_launcher_failed)
    fun activatingDualMessenger() = res(R.string.msg_dual_activating)
    fun dualMessengerActivated() = res(R.string.msg_dual_activated)
    fun dualMessengerFailed(reason: UiText) = res(R.string.msg_dual_failed, reason)
    fun auditCleared() = res(R.string.msg_audit_cleared)
    fun reconcileDone() = res(R.string.msg_profiles_up_to_date)
    fun reconcileFailed() = res(R.string.msg_profiles_unreadable)
    fun backupSaved() = res(R.string.msg_backup_saved)
    fun backupFailed(reason: String) = res(R.string.msg_backup_failed, reason)
    fun restoreSummary(cloned: Int, failed: Int, skipped: Int) = res(R.string.msg_restore_summary, cloned, failed, skipped)
    fun restoreNotSelected() = res(R.string.msg_restore_not_selected)
    fun restoreNoResult() = res(R.string.msg_restore_no_result)
    fun restorePresetsLabel() = res(R.string.export_part_presets)
    fun restoreSettingsLabel() = res(R.string.export_part_settings)
    fun restorePresetsApplied(applied: Int, failed: Int) = res(R.string.msg_presets_applied, applied, failed)

    fun restoreSkipReason(reason: SkipReason): UiText = res(
        when (reason) {
            SkipReason.NOT_INSTALLED_IN_HOST -> R.string.msg_skip_not_installed
            SkipReason.NO_MATCHING_PROFILE -> R.string.msg_skip_no_profile
            SkipReason.PROFILE_RESTRICTED -> R.string.msg_skip_restricted
        }
    )

    fun backupProblem(problem: BackupProblem): UiText = res(
        when (problem) {
            BackupProblem.TOO_LARGE -> R.string.backup_problem_too_large
            BackupProblem.NOT_A_BACKUP -> R.string.backup_problem_not_a_backup
            BackupProblem.CORRUPT -> R.string.backup_problem_corrupt
            BackupProblem.NEWER_VERSION -> R.string.backup_problem_newer_version
        }
    )

    fun removedHostCopy() = res(R.string.msg_host_copy_removed)

    fun removingAction(appName: String) = res(R.string.msg_action_removing, appName)
    fun cloningAction(appName: String) = res(R.string.msg_action_cloning, appName)
    fun settingAction(op: String) = res(R.string.msg_action_setting, op)

    fun failure(action: UiText, result: OpResult): UiText = when (result) {
        is OpResult.Success -> res(R.string.msg_action_succeeded, action)
        OpResult.ShizukuUnavailable -> res(R.string.msg_action_no_shizuku, action)
        is OpResult.Failure -> res(R.string.msg_action_failed, action, describe(result.code))
    }

    fun describe(code: PmErrorCode): UiText = res(
        when (code) {
            PmErrorCode.NOT_INSTALLED_FOR_USER -> R.string.pm_error_not_installed
            PmErrorCode.DEVICE_POLICY_BLOCKED -> R.string.pm_error_policy
            PmErrorCode.OWNER_BLOCKED -> R.string.pm_error_owner
            PmErrorCode.USER_RESTRICTED -> R.string.pm_error_restricted
            PmErrorCode.SECURITY_EXCEPTION -> R.string.pm_error_security
            PmErrorCode.TIMEOUT -> R.string.pm_error_timeout
            PmErrorCode.UNKNOWN -> R.string.pm_error_unknown
        }
    )

    fun bulkSummary(kind: BulkKind, items: List<Pair<String, OpResult>>): UiText {
        val ok = items.count { it.second is OpResult.Success }
        val id = if (kind == BulkKind.CLONE) R.plurals.msg_bulk_cloned else R.plurals.msg_bulk_removed
        return plural(id, items.size, ok, items.size)
    }
}
