package com.mh.surprisebox

import android.content.Intent
import com.mh.surprisebox.core.ShareSurpriseHelper
import com.mh.surprisebox.data.LocalSurpriseRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShareSurpriseHelperTest {

    @Test
    fun buildShareTextIncludesTitleContentAndAppNameWithoutPrivateData() {
        val surprise = LocalSurpriseRepository().getAllSurprises().first()
        val signature = "تمت المشاركة من تطبيق صندوق المفاجآت"

        val text = ShareSurpriseHelper.buildShareText(surprise, signature)

        assertTrue(text.contains(surprise.title))
        assertTrue(text.contains(surprise.content))
        assertTrue(text.contains("صندوق المفاجآت"))
        assertFalse(text.contains("المفضلة"))
        assertFalse(text.contains("سجل المشاهدة"))
    }

    @Test
    fun createSendIntentUsesActionSendPlainTextAndNoHardcodedPackage() {
        val surprise = LocalSurpriseRepository().getAllSurprises().first()
        val intent = ShareSurpriseHelper.createSendIntent(
            surprise = surprise,
            appSignature = "تمت المشاركة من تطبيق صندوق المفاجآت",
        )

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals(surprise.title, intent.getStringExtra(Intent.EXTRA_SUBJECT))
        assertTrue(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains(surprise.content))
        assertNull(intent.`package`)
    }

    @Test
    fun shareSurpriseReturnsFalseWithoutTargetAndLaunchesChooserWithTarget() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val surprise = LocalSurpriseRepository().getAllSurprises().first()

        assertFalse(ShareSurpriseHelper.shareSurprise(context, surprise))

        val component = android.content.ComponentName("com.test.app", "com.test.app.ShareTarget")
        val activityInfo = android.content.pm.ActivityInfo().apply {
            packageName = component.packageName
            name = component.className
            exported = true
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = component.packageName
            }
        }
        val resolveInfo = android.content.pm.ResolveInfo().apply {
            this.activityInfo = activityInfo
        }
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(
            Intent(Intent.ACTION_SEND).apply { type = "text/plain" },
            resolveInfo,
        )

        val resolved = ShareSurpriseHelper.createSendIntent(surprise, "sig").resolveActivity(context.packageManager)
        org.junit.Assert.assertNotNull("Expected resolveActivity to match registered target", resolved)
        assertTrue(ShareSurpriseHelper.shareSurprise(context, surprise))

        val started = org.robolectric.Shadows.shadowOf(context).nextStartedActivity
        org.junit.Assert.assertNotNull("Expected startActivity(chooser) on Application context", started)
        assertEquals(Intent.ACTION_CHOOSER, started!!.action)
    }
}
