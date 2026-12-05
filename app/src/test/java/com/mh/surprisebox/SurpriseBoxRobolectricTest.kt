package com.mh.surprisebox

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mh.surprisebox.data.LocalFavoritesRepository
import com.mh.surprisebox.data.LocalHistoryRepository
import com.mh.surprisebox.data.LocalSurpriseRepository
import com.mh.surprisebox.data.SurpriseRepository
import com.mh.surprisebox.data.local.SurpriseBoxDatabase
import com.mh.surprisebox.data.preferences.LocalSettingsRepository
import com.mh.surprisebox.domain.model.AppThemeMode
import com.mh.surprisebox.domain.model.BoxOpeningState
import com.mh.surprisebox.domain.model.SurpriseCategory
import com.mh.surprisebox.domain.model.SurpriseItem
import com.mh.surprisebox.domain.random.SurprisePicker
import com.mh.surprisebox.navigation.AppRoutes
import com.mh.surprisebox.navigation.SurpriseBoxApp
import com.mh.surprisebox.ui.screens.home.HomeScreen
import com.mh.surprisebox.ui.theme.SurpriseBoxTheme
import com.mh.surprisebox.ui.viewmodel.SurpriseBoxViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SurpriseBoxRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun awaitBoxOpeningCompleted(viewModel: SurpriseBoxViewModel) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            shadowOf(android.os.Looper.getMainLooper()).idleFor(50, TimeUnit.MILLISECONDS)
            viewModel.uiState.value.currentSurprise != null &&
                viewModel.uiState.value.boxOpeningState is BoxOpeningState.Idle
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun appMetadataArabicResourcesAndOfflinePermissionsAreValid() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("صندوق المفاجآت", context.getString(R.string.app_name))
        assertEquals("com.mh.surprisebox", context.packageName)

        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val permissions = packageInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(
            "App must remain strictly offline without INTERNET permission",
            Manifest.permission.INTERNET in permissions,
        )
    }

    @Test
    fun themeEnforcesRtlLayoutDirection() {
        var detectedDirection: LayoutDirection? = null
        composeTestRule.setContent {
            SurpriseBoxTheme {
                detectedDirection = LocalLayoutDirection.current
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, detectedDirection)
    }

    @Test
    fun openingStateDisablesRepeatedPressesInHomeScreen() {
        composeTestRule.setContent {
            SurpriseBoxTheme {
                HomeScreen(
                    reduceMotion = false,
                    totalSurprisesCount = 200,
                    favoritesCount = 0,
                    boxOpeningState = BoxOpeningState.Opening,
                    onOpenBoxClick = {},
                    onFavoritesClick = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_box_button").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun openBoxNavigatesToSurpriseAndAnotherSurpriseWorksWithoutDuplicateScreens() {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(1234)),
        )

        composeTestRule.setContent {
            SurpriseBoxApp(
                viewModel = viewModel,
                startDestination = AppRoutes.ROUTE_HOME,
            )
        }
        composeTestRule.waitForIdle()

        // Home screen displays 200 surprises indicator
        composeTestRule.onNodeWithTag("home_app_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("المفاجآت المتاحة: 200 مفاجأة جاهزة للاكتشاف").assertIsDisplayed()

        // Tap open box and wait for Opening -> Revealing -> Completed -> Navigation
        composeTestRule.onNodeWithTag("open_box_button").performScrollTo().performClick()
        awaitBoxOpeningCompleted(viewModel)

        val firstSurprise = viewModel.uiState.value.currentSurprise!!
        composeTestRule.onNodeWithTag("surprise_category").assertIsDisplayed()
        composeTestRule.onNodeWithText(firstSurprise.title).assertIsDisplayed()
        composeTestRule.onNodeWithText(firstSurprise.content).assertIsDisplayed()

        // Press "مفاجأة أخرى" and verify a different surprise is shown in place
        composeTestRule.onNodeWithTag("another_surprise_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val secondSurprise = viewModel.uiState.value.currentSurprise!!
        assertNotEquals(firstSurprise.id, secondSurprise.id)
        composeTestRule.onNodeWithText(secondSurprise.title).assertIsDisplayed()

        // Back button returns directly to Home (no duplicate Surprise screens stacked)
        composeTestRule.onNodeWithTag("surprise_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_box_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun recompositionDoesNotChangeCurrentSurprise() {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(77)),
        )
        viewModel.setReduceMotion(true)

        var triggerCounter by mutableIntStateOf(0)

        composeTestRule.setContent {
            val ignored = triggerCounter
            if (ignored >= 0) {
                SurpriseBoxApp(
                    viewModel = viewModel,
                    startDestination = AppRoutes.ROUTE_HOME,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_box_button").performScrollTo().performClick()
        awaitBoxOpeningCompleted(viewModel)

        val pickedIdBefore = viewModel.uiState.value.currentSurprise!!.id
        val revealKeyBefore = viewModel.uiState.value.surpriseRevealKey

        // Force multiple recompositions
        composeTestRule.runOnUiThread {
            triggerCounter += 1
            triggerCounter += 1
        }
        composeTestRule.waitForIdle()

        assertEquals(pickedIdBefore, viewModel.uiState.value.currentSurprise!!.id)
        assertEquals(revealKeyBefore, viewModel.uiState.value.surpriseRevealKey)
    }

    @Test
    fun reducedMotionRespectedAndCompletesQuickly() {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(2026)),
        )

        composeTestRule.setContent {
            SurpriseBoxApp(
                viewModel = viewModel,
                startDestination = AppRoutes.ROUTE_HOME,
            )
        }
        composeTestRule.waitForIdle()

        // Enable reduce motion via Settings screen
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_reduce_motion_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.settings.reduceMotion)

        // Return to Home and open box with reduced motion active
        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_box_button").performScrollTo().performClick()
        awaitBoxOpeningCompleted(viewModel)

        composeTestRule.onNodeWithTag("surprise_title").assertIsDisplayed()
    }

    @Test
    fun emptyRepositoryDisplaysSafeMessageWithoutCrashing() {
        val emptyRepo = object : SurpriseRepository {
            override fun getAllSurprises(): List<SurpriseItem> = emptyList()
            override fun getSurprisesByCategory(category: SurpriseCategory): List<SurpriseItem> = emptyList()
            override fun getTotalCount(): Int = 0
        }
        val viewModel = SurpriseBoxViewModel(emptyRepo)

        composeTestRule.setContent {
            SurpriseBoxApp(
                viewModel = viewModel,
                startDestination = AppRoutes.ROUTE_HOME,
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_empty_error").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_box_button").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun roomFavoritesAndHistoryFlowOpenSavedItemAndClearWithConfirmation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SurpriseBoxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val surpriseRepo = LocalSurpriseRepository()
        val viewModel = SurpriseBoxViewModel(
            repository = surpriseRepo,
            picker = SurprisePicker(random = Random(505)),
            favoritesRepository = LocalFavoritesRepository(db.favoriteDao(), surpriseRepo),
            historyRepository = LocalHistoryRepository(db.historyDao(), surpriseRepo),
        )
        viewModel.setReduceMotion(true)

        try {
            composeTestRule.setContent {
                SurpriseBoxApp(
                    viewModel = viewModel,
                    startDestination = AppRoutes.ROUTE_HOME,
                )
            }
            composeTestRule.waitForIdle()

            // Open box -> display surprise -> view recorded in Room history
            composeTestRule.onNodeWithTag("open_box_button").performScrollTo().performClick()
            awaitBoxOpeningCompleted(viewModel)

            val firstSurprise = viewModel.uiState.value.currentSurprise!!
            composeTestRule.onNodeWithTag("save_favorite_button")
                .performScrollTo()
                .assertTextContains("حفظ في المفضلة")

            // Add to Room favorites and confirm button text updates
            composeTestRule.onNodeWithTag("save_favorite_button").performClick()
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(30, TimeUnit.MILLISECONDS)
                viewModel.uiState.value.isCurrentFavorite
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("save_favorite_button")
                .assertTextContains("محفوظة في المفضلة")

            // Back to Home and switch to Favorites screen
            composeTestRule.onNodeWithTag("surprise_back_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("nav_favorites").performClick()
            composeTestRule.waitForIdle()

            // Favorites tab shows saved Room item and opening it preserves saved state
            composeTestRule.onNodeWithTag("favorites_list").assertIsDisplayed()
            composeTestRule.onNodeWithTag("favorite_card_${firstSurprise.id}").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithText(firstSurprise.title).assertIsDisplayed()
            composeTestRule.onNodeWithTag("save_favorite_button")
                .performScrollTo()
                .assertTextContains("محفوظة في المفضلة")

            // Return to Favorites -> History tab -> verify recorded entry & clear after confirmation
            composeTestRule.onNodeWithTag("surprise_back_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("tab_history").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("history_list").assertIsDisplayed()
            composeTestRule.onNodeWithText(firstSurprise.title).assertIsDisplayed()

            composeTestRule.onNodeWithTag("clear_history_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("clear_history_dialog").assertIsDisplayed()
            composeTestRule.onNodeWithTag("confirm_clear_history_button").performClick()

            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(30, TimeUnit.MILLISECONDS)
                viewModel.uiState.value.historyRecords.isEmpty()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("history_empty_state").assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun emptyFavoritesAndEmptyHistoryStatesRenderProperly() {
        val viewModel = SurpriseBoxViewModel()
        composeTestRule.setContent {
            SurpriseBoxApp(
                viewModel = viewModel,
                startDestination = AppRoutes.ROUTE_HOME,
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_favorites").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("favorites_empty_state").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tab_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_empty_state").assertIsDisplayed()
    }

    @Test
    fun settingsScreenPersistsChangesIntoDataStore() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsFile = File(context.filesDir, "ui_test_settings_${System.nanoTime()}.preferences_pb")
        val dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(scope = dsScope) { prefsFile }
        val settingsRepo = LocalSettingsRepository(dataStore)
        val viewModel = SurpriseBoxViewModel(settingsRepository = settingsRepo)

        try {
            composeTestRule.setContent {
                SurpriseBoxApp(
                    viewModel = viewModel,
                    startDestination = AppRoutes.ROUTE_HOME,
                )
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("nav_settings").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("theme_mode_dark").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("settings_sound_switch").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("settings_vibration_switch").performScrollTo().performClick()
            composeTestRule.onNodeWithTag("settings_reduce_motion_switch").performScrollTo().performClick()

            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                shadowOf(android.os.Looper.getMainLooper()).idleFor(30, TimeUnit.MILLISECONDS)
                val persisted = runBlocking { settingsRepo.settingsFlow.first() }
                persisted.themeMode == AppThemeMode.DARK &&
                    !persisted.soundEnabled &&
                    !persisted.vibrationEnabled &&
                    persisted.reduceMotion
            }
        } finally {
            dsScope.cancel()
            prefsFile.delete()
        }
    }

    @Test
    fun shareButtonShowsSafeFallbackWhenNoShareAppAvailable() {
        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(303)),
        )
        viewModel.setReduceMotion(true)
        viewModel.openSavedSurprise(LocalSurpriseRepository().getAllSurprises().first())

        composeTestRule.setContent {
            SurpriseBoxApp(
                viewModel = viewModel,
                startDestination = AppRoutes.ROUTE_SURPRISE,
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("share_surprise_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("لا يوجد تطبيق متاح للمشاركة على هذا الجهاز حالياً")
            .assertIsDisplayed()
    }

    @Test
    fun shareButtonLaunchesAndroidSharesheetChooserIntent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = shadowOf(context.packageManager)
        val component = ComponentName("com.test.sharetarget", "com.test.sharetarget.ShareActivity")
        val activityInfo = ActivityInfo().apply {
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
        @Suppress("DEPRECATION")
        shadowPm.addResolveInfoForIntent(
            Intent(Intent.ACTION_SEND).apply { type = "text/plain" },
            resolveInfo,
        )

        val viewModel = SurpriseBoxViewModel(
            repository = LocalSurpriseRepository(),
            picker = SurprisePicker(random = Random(303)),
        )
        viewModel.setReduceMotion(true)
        val surprise = LocalSurpriseRepository().getAllSurprises().first()
        viewModel.openSavedSurprise(surprise)

        var hostActivity: Activity? = null
        composeTestRule.setContent {
            hostActivity = androidx.compose.ui.platform.LocalContext.current as? Activity
            SurpriseBoxApp(
                viewModel = viewModel,
                startDestination = AppRoutes.ROUTE_SURPRISE,
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("share_surprise_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val startedIntent = shadowOf(hostActivity).nextStartedActivity
            ?: shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>())
                .nextStartedActivity
        assertNotNull("Expected Android Sharesheet chooser intent to be started", startedIntent)
        assertEquals(Intent.ACTION_CHOOSER, startedIntent!!.action)

        @Suppress("DEPRECATION")
        val targetIntent = startedIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_SEND, targetIntent!!.action)
        assertEquals("text/plain", targetIntent.type)
        val sharedText = targetIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(sharedText.contains(surprise.title))
        assertTrue(sharedText.contains(surprise.content))
        assertTrue(sharedText.contains("صندوق المفاجآت"))
    }

    @Test
    fun soundFeedbackRespectsSystemSilentAndZeroVolumeModes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager

        audioManager.ringerMode = android.media.AudioManager.RINGER_MODE_SILENT
        assertFalse(com.mh.surprisebox.core.BoxFeedbackHelper.canPlaySound(context))

        audioManager.ringerMode = android.media.AudioManager.RINGER_MODE_NORMAL
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, 0, 0)
        assertFalse(com.mh.surprisebox.core.BoxFeedbackHelper.canPlaySound(context))

        audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, 5, 0)
        assertTrue(com.mh.surprisebox.core.BoxFeedbackHelper.canPlaySound(context))
    }

    @Test
    @Config(qualifiers = "w720dp-h800dp")
    fun largeFontScaleAndWideScreenNavigationRailRenderCleanly() {
        val viewModel = SurpriseBoxViewModel()
        composeTestRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides
                    androidx.compose.ui.unit.Density(density = 1f, fontScale = 1.5f)
            ) {
                SurpriseBoxApp(
                    viewModel = viewModel,
                    startDestination = AppRoutes.ROUTE_HOME,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("side_navigation_rail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_box_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_mode_dark").performScrollTo().assertIsDisplayed()
    }
}
