package com.mh.surprisebox

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.mh.surprisebox.data.preferences.LocalSettingsRepository
import com.mh.surprisebox.domain.model.AppThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsDataStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createScope(): Pair<Job, CoroutineScope> {
        val job = SupervisorJob()
        return job to CoroutineScope(job + Dispatchers.IO)
    }

    @Test
    fun defaultSettingsReturnedWhenNoPreferencesSaved() = runBlocking {
        val file = File(tempFolder.root, "defaults_settings.preferences_pb")
        val (job, scope) = createScope()
        try {
            val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
            val repo = LocalSettingsRepository(dataStore)
            val settings = repo.settingsFlow.first()

            assertEquals(AppThemeMode.SYSTEM, settings.themeMode)
            assertTrue(settings.soundEnabled)
            assertTrue(settings.vibrationEnabled)
            assertFalse(settings.reduceMotion)
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test
    fun themeModePersistsAndRestoresAfterRestart() = runBlocking {
        val file = File(tempFolder.root, "theme_restart.preferences_pb")
        val (job1, scope1) = createScope()
        try {
            val ds1 = PreferenceDataStoreFactory.create(scope = scope1) { file }
            val repo1 = LocalSettingsRepository(ds1)
            repo1.updateThemeMode(AppThemeMode.DARK)
            assertEquals(AppThemeMode.DARK, repo1.settingsFlow.first().themeMode)
        } finally {
            job1.cancelAndJoin()
        }

        val (job2, scope2) = createScope()
        try {
            val ds2 = PreferenceDataStoreFactory.create(scope = scope2) { file }
            val repo2 = LocalSettingsRepository(ds2)
            assertEquals(AppThemeMode.DARK, repo2.settingsFlow.first().themeMode)

            repo2.updateThemeMode(AppThemeMode.LIGHT)
            assertEquals(AppThemeMode.LIGHT, repo2.settingsFlow.first().themeMode)
        } finally {
            job2.cancelAndJoin()
        }
    }

    @Test
    fun soundVibrationAndReduceMotionPersistAcrossRestart() = runBlocking {
        val file = File(tempFolder.root, "toggles_restart.preferences_pb")
        val (job1, scope1) = createScope()
        try {
            val ds1 = PreferenceDataStoreFactory.create(scope = scope1) { file }
            val repo1 = LocalSettingsRepository(ds1)
            repo1.setSoundEnabled(false)
            repo1.setVibrationEnabled(false)
            repo1.setReduceMotion(true)
        } finally {
            job1.cancelAndJoin()
        }

        val (job2, scope2) = createScope()
        try {
            val ds2 = PreferenceDataStoreFactory.create(scope = scope2) { file }
            val repo2 = LocalSettingsRepository(ds2)
            val restored = repo2.settingsFlow.first()

            assertFalse(restored.soundEnabled)
            assertFalse(restored.vibrationEnabled)
            assertTrue(restored.reduceMotion)
        } finally {
            job2.cancelAndJoin()
        }
    }
}
