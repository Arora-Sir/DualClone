package com.mohitarora.dualclone

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mohitarora.dualclone.core.common.UiText
import com.mohitarora.dualclone.domain.model.OpResult
import com.mohitarora.dualclone.domain.model.PmErrorCode
import com.mohitarora.dualclone.ui.viewmodel.BulkKind
import com.mohitarora.dualclone.ui.viewmodel.Messages
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class ChineseMessageTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val chinese = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocale(Locale.SIMPLIFIED_CHINESE) }
    )

    @Test
    fun nestedArgumentsResolveInTheSameLanguage() {
        assertEquals(
            "已将 WhatsApp 分身到工作资料",
            Messages.cloned("WhatsApp", UiText.Res(R.string.profile_kind_work)).resolve(chinese)
        )
        assertEquals(
            "移除 WhatsApp失败。命令执行超时。",
            Messages.failure(Messages.removingAction("WhatsApp"), OpResult.Failure(PmErrorCode.TIMEOUT, "")).resolve(chinese)
        )
    }

    @Test
    fun pluralMessagesFormatBothNumbers() {
        val items = listOf("a" to OpResult.Success(verified = true), "b" to OpResult.ShizukuUnavailable)
        assertEquals("已移除 1 个应用，共 2 个", Messages.bulkSummary(BulkKind.REMOVE, items).resolve(chinese))
    }
}
