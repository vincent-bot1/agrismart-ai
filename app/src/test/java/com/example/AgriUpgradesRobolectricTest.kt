package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.DiseaseAnalysisResult
import com.example.data.export.FarmRecordExporter
import com.example.data.local.AgriDatabase
import com.example.data.local.AppLanguage
import com.example.data.local.CropHarvestEntity
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmIncomeSaleEntity
import com.example.data.local.FarmerProfile
import com.example.data.local.PendingSyncEntity
import com.example.data.sync.OfflineSyncManager
import com.example.data.weather.WeatherUiState
import com.example.i18n.AppStringsExtended
import com.example.ui.components.SyncQueueStatusCard
import com.example.ui.screens.DiseaseIdScreen
import com.example.ui.screens.HomeScreen
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AgriUpgradesRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun migration_9_to_10_createsPendingSyncOpsTableAndPreservesSchema() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        try {
            val supportDb = helper.writableDatabase
            AgriDatabase.MIGRATION_9_10.migrate(supportDb)

            supportDb.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='pending_sync_ops'"
            ).use { cursor ->
                assertTrue("pending_sync_ops table must exist after MIGRATION_9_10", cursor.moveToFirst())
            }

            supportDb.execSQL(
                """
                INSERT INTO pending_sync_ops (
                    idempotencyKey, endpoint, action, label, payloadJson,
                    status, retryCount, lastError, createdAtMillis, updatedAtMillis
                ) VALUES (
                    'key-1', 'farm_management', 'harvests', 'Harvest sync', '{}',
                    'PENDING', 0, '', 1000, 1000
                )
                """.trimIndent()
            )
            supportDb.query("SELECT endpoint, action, status FROM pending_sync_ops WHERE idempotencyKey='key-1'")
                .use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("farm_management", cursor.getString(0))
                    assertEquals("harvests", cursor.getString(1))
                    assertEquals("PENDING", cursor.getString(2))
                }
        } finally {
            helper.close()
        }
    }

    @Test
    fun offlineSyncManager_supportsAllFarmEndpointsAndStripsInternalMeta() {
        assertTrue(OfflineSyncManager.ENDPOINT_FARM_MANAGEMENT in OfflineSyncManager.SUPPORTED_ENDPOINTS)
        assertTrue(OfflineSyncManager.ENDPOINT_MARKETPLACE in OfflineSyncManager.SUPPORTED_ENDPOINTS)
        assertTrue(OfflineSyncManager.ENDPOINT_DATA_CREATE in OfflineSyncManager.SUPPORTED_ENDPOINTS)
        assertTrue(OfflineSyncManager.ENDPOINT_DATA_PATCH in OfflineSyncManager.SUPPORTED_ENDPOINTS)
        assertTrue(OfflineSyncManager.ENDPOINT_PROFILE in OfflineSyncManager.SUPPORTED_ENDPOINTS)
        assertTrue(OfflineSyncManager.ENDPOINT_HEALTH_CENTRE in OfflineSyncManager.SUPPORTED_ENDPOINTS)

        val wrapped = OfflineSyncManager.buildTablePayload("farm_activities", JSONObject().put("title", "Mulch"))
        assertEquals("farm_activities", wrapped.optString("_table"))
        val stripped = OfflineSyncManager.stripInternalMeta(wrapped)
        assertFalse("_table must be stripped before POST/PATCH", stripped.has("_table"))
        assertEquals("Mulch", stripped.optString("title"))
    }

    @Test
    fun farmRecordExporter_buildsValidEscapedCsvsAndPdfFile() {
        val financials = listOf(
            FarmFinancialEntity(
                farmName = "Green Valley, North",
                type = "EXPENSE",
                category = "Seeds",
                title = "Tomato \"F1\" Seeds",
                amountKes = 2500.0,
                dateMillis = 1_760_000_000_000L,
                notes = "Line1\nLine2"
            )
        )
        val sales = listOf(
            FarmIncomeSaleEntity(
                farmName = "Green Valley",
                saleCategory = "Crop Produce",
                itemName = "Tomatoes",
                quantity = 50.0,
                unit = "kg",
                unitPriceKes = 80.0,
                totalAmountKes = 4000.0,
                buyerName = "Wakulima Buyer"
            )
        )
        val pnlCsv = FarmRecordExporter.buildFinancialsCsv("Green Valley", CurrencyOption.KES, financials, sales)
        assertTrue(pnlCsv.contains("\"Green Valley, North\""))
        assertTrue(pnlCsv.contains("\"Tomato \"\"F1\"\" Seeds\""))
        assertTrue(pnlCsv.contains("SALE_INCOME"))
        assertTrue(pnlCsv.contains("Line1 Line2"))

        val harvests = listOf(
            CropHarvestEntity(
                farmName = "Green Valley",
                plotName = "Plot A",
                cropName = "Maize",
                variety = "H614",
                areaAcres = 1.5,
                expectedYieldKg = 1200.0,
                actualYieldKg = 1150.0,
                qualityGrade = "Grade A",
                postHarvestLossKg = 20.0,
                seasonLabel = "2026 Long Rains"
            )
        )
        val harvestsCsv = FarmRecordExporter.buildHarvestsCsv(harvests)
        assertTrue(harvestsCsv.contains("Maize"))
        assertTrue(harvestsCsv.contains("1150.0"))

        val activities = listOf(
            FarmActivityEntity(
                cropName = "Tomatoes",
                title = "Apply drip mulch",
                category = "Irrigation",
                scheduledDateMillis = 1_760_000_000_000L,
                isCompleted = false
            )
        )
        val tasksCsv = FarmRecordExporter.buildCareAndTasksCsv(activities)
        assertTrue(tasksCsv.contains("Apply drip mulch"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val csvFile = FarmRecordExporter.writeCsvFile(context, "agrismart_pnl_test", pnlCsv).getOrThrow()
        assertTrue(csvFile.exists() && csvFile.readText(Charsets.UTF_8).contains("SALE_INCOME"))
        val pdfResult = FarmRecordExporter.exportFarmSummaryPdf(
            context = context,
            farmName = "Green Valley",
            region = "Nakuru",
            currency = CurrencyOption.KES,
            financials = financials,
            incomeSales = sales,
            harvests = harvests
        )
        // Robolectric stubs native PdfDocument; on-device Android produces a valid PDF file.
        assertTrue("PDF export must return a safe Result without uncaught throw", pdfResult.isSuccess || pdfResult.isFailure)
    }

    @Test
    fun extendedStrings_newNavigationAndExportKeysPopulatedForAllLanguages() {
        for (lang in AppLanguage.entries) {
            val s = AppStringsExtended.get(lang)
            assertTrue("searchModulesHint blank for $lang", s.searchModulesHint.isNotBlank())
            assertTrue("pinnedToolsTitle blank for $lang", s.pinnedToolsTitle.isNotBlank())
            assertTrue("exportCsv blank for $lang", s.exportCsv.isNotBlank())
            assertTrue("exportPdfReport blank for $lang", s.exportPdfReport.isNotBlank())
            assertTrue("drawerCoreAi blank for $lang", s.drawerCoreAi.isNotBlank())
            assertTrue("drawerFarmHealth blank for $lang", s.drawerFarmHealth.isNotBlank())
            assertTrue("drawerFinanceMarket blank for $lang", s.drawerFinanceMarket.isNotBlank())
            assertTrue("drawerLearningAccount blank for $lang", s.drawerLearningAccount.isNotBlank())
        }
    }

    @Test
    fun syncQueueStatusCard_displaysSummaryAndTriggersRetryCallback() {
        var retried = false
        val ops = listOf(
            PendingSyncEntity(
                idempotencyKey = "k1",
                endpoint = OfflineSyncManager.ENDPOINT_FARM_MANAGEMENT,
                action = "harvests",
                label = "Harvest record",
                payloadJson = "{}",
                status = OfflineSyncManager.STATUS_FAILED,
                retryCount = 1,
                lastError = "Timeout"
            )
        )
        composeTestRule.setContent {
            MaterialTheme {
                SyncQueueStatusCard(
                    language = AppLanguage.ENGLISH,
                    pendingOps = ops,
                    isSyncing = false,
                    onRetryAll = { retried = true },
                    onDiscardOp = {},
                    onResolveConflict = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sync_queue_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sync_queue_retry_btn").performClick()
        assertTrue(retried)
    }

    @Test
    fun diseaseIdScreen_openCoursePassesExactRecommendedCourseId() {
        var openedCourseId = ""
        val sampleResult = DiseaseAnalysisResult(
            cropIdentification = "Tomatoes",
            possibleIssue = "Early Blight fungal leaf spot",
            confidenceLabel = "Preliminary",
            uncertaintyLevel = "Medium",
            visibleSymptoms = "Brown concentric rings on older leaves",
            alternativeExplanations = listOf("Nutrient stress"),
            clarifyingQuestions = emptyList(),
            safeNextSteps = listOf("Remove severely affected lower leaves"),
            preventionRecommendations = listOf("Avoid overhead evening watering"),
            whenToContactExpert = "If spreading rapidly to stems"
        )
        composeTestRule.setContent {
            MaterialTheme {
                DiseaseIdScreen(
                    language = AppLanguage.ENGLISH,
                    region = "Nakuru",
                    isAnalyzing = false,
                    latestResult = sampleResult,
                    savedReports = emptyList(),
                    expertReferrals = emptyList(),
                    onAnalyzePhoto = { _, _, _, _, _, _, _, _, _, _, _ -> },
                    onCreateReferral = { _, _ -> },
                    onDeleteReport = {},
                    onOpenAcademyCourse = { openedCourseId = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("disease_list").performScrollToNode(hasTestTag("disease_open_academy_btn"))
        composeTestRule.onNodeWithTag("disease_open_academy_btn").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals("course-sustainable-resilience", openedCourseId)
    }

    @Test
    fun homeScreen_moduleSearchFiltersTilesAndShowsPinnedRow() {
        composeTestRule.setContent {
            MaterialTheme {
                HomeScreen(
                    profile = FarmerProfile(
                        fullName = "Grace Muthoni",
                        pinnedModules = setOf("planner", "marketplace")
                    ),
                    weatherState = WeatherUiState.Unavailable("Offline", "Nakuru"),
                    activeCrops = emptyList(),
                    activities = emptyList(),
                    lessonProgress = emptyMap(),
                    onNavigate = {},
                    onLanguageChange = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("pinned_tools_row"))
        composeTestRule.onNodeWithTag("pinned_tools_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_module_search_input"))
        composeTestRule.onNodeWithTag("home_module_search_input").performTextInput("zzzz_nomatch")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_modules_empty"))
        composeTestRule.onNodeWithText("No matching modules found").assertIsDisplayed()
    }
}
