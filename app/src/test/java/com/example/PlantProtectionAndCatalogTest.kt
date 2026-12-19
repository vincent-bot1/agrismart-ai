package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.CropCatalog
import com.example.data.catalog.PlantTreatmentCatalog
import com.example.data.local.AgriDatabase
import com.example.data.local.AppLanguage
import com.example.i18n.AppStringsExtended
import com.example.ui.components.TreatmentProtocolCard
import com.example.ui.screens.cropFamilyFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlantProtectionAndCatalogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun cropCatalogIncludesAllTwentyNineGuidesAndEastAfricanCashCrops() {
        val ids = CropCatalog.allCrops.map { it.id }.toSet()
        assertEquals(29, CropCatalog.allCrops.size)
        listOf(
            "pixie_citrus",
            "coconut",
            "pawpaw",
            "passion_fruits",
            "coffee",
            "tea",
            "pyrethrum",
            "cashew",
            "cassava",
            "sweet_potato",
            "okra",
            "macadamia"
        ).forEach { expectedId ->
            assertTrue("Missing crop guide: $expectedId", ids.contains(expectedId))
        }
    }

    @Test
    fun plantTreatmentCatalogCoversRegionalCropsWithStepsChecklistsAndControls() {
        assertTrue("Expected at least 20 protocols", PlantTreatmentCatalog.protocols.size >= 20)

        val requiredCrops = listOf(
            "Pixie", "Coconut", "Pawpaw", "Passion", "Pyrethrum", "Coffee",
            "Tea", "Cashew", "Avocados", "Mangoes", "Bananas", "Tomatoes", "Maize", "Beans"
        )
        requiredCrops.forEach { crop ->
            val matches = PlantTreatmentCatalog.filterProtocols(query = "", cropFilter = crop)
            assertTrue("Expected treatment protocols for $crop", matches.isNotEmpty())
        }

        // Swahili query works offline
        assertTrue(PlantTreatmentCatalog.filterProtocols("Kahawa", "All").isNotEmpty())
        assertTrue(PlantTreatmentCatalog.filterProtocols("Pareto", "All").isNotEmpty())
        assertTrue(PlantTreatmentCatalog.filterProtocols("Mnazi", "All").isNotEmpty())

        // Kind filter works
        assertTrue(PlantTreatmentCatalog.filterProtocols("", "All", "Diseases").all { it.kind == "disease" })
        assertTrue(PlantTreatmentCatalog.filterProtocols("", "All", "Pests").all { it.kind == "pest" })
        assertTrue(PlantTreatmentCatalog.filterProtocols("", "All", "Organic").isNotEmpty())

        PlantTreatmentCatalog.protocols.forEach { p ->
            assertTrue("swahiliTitle blank for ${p.slug}", p.swahiliTitle.isNotBlank())
            assertTrue("regionNotes blank for ${p.slug}", p.regionNotes.isNotBlank())
            assertTrue("culturalAndOrganicControl blank for ${p.slug}", p.culturalAndOrganicControl.isNotBlank())
            assertTrue("recommendedRegisteredClasses blank for ${p.slug}", p.recommendedRegisteredClasses.isNotBlank())
            assertTrue("safetyAndPhiNote blank for ${p.slug}", p.safetyAndPhiNote.isNotBlank())
            assertTrue("referenceSources blank for ${p.slug}", p.referenceSources.isNotBlank())
            assertTrue("Expected >=4 treatmentSteps for ${p.slug}", p.treatmentSteps.size >= 4)
            p.treatmentSteps.forEachIndexed { idx, step ->
                assertEquals("Step numbers must be sequential for ${p.slug}", idx + 1, step.stepNumber)
                assertTrue("Step instruction blank for ${p.slug}", step.instruction.isNotBlank())
                assertTrue("Step swahiliInstruction blank for ${p.slug}", step.swahiliInstruction.isNotBlank())
            }
            assertTrue("Expected >=4 remedyChecklist items for ${p.slug}", p.remedyChecklist.size >= 4)
            val types = p.remedyChecklist.map { it.remedyType }.toSet()
            assertTrue(
                "Protocol ${p.slug} must include Organic/Biological/Cultural guidance",
                types.any { it == "Organic" || it == "Biological" || it == "Cultural" }
            )
            assertTrue(
                "Protocol ${p.slug} must include Chemical/regulated class guidance",
                types.contains("Chemical")
            )
            p.remedyChecklist.forEach { item ->
                assertTrue("Checklist label blank for ${p.slug}/${item.id}", item.label.isNotBlank())
                assertTrue("Checklist swahiliLabel blank for ${p.slug}/${item.id}", item.swahiliLabel.isNotBlank())
            }
        }
    }

    @Test
    fun treatmentProtocolCardExpandsAndTogglesLocalizedRemedyChecklist() {
        val protocol = PlantTreatmentCatalog.protocols.first { it.slug == "coffee-berry-disease-cbd" }
        val firstItem = protocol.remedyChecklist.first()
        var toggledKey = ""
        var toggledState = false

        composeTestRule.setContent {
            MaterialTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TreatmentProtocolCard(
                        protocol = protocol,
                        language = AppLanguage.ENGLISH,
                        ext = AppStringsExtended.get(AppLanguage.ENGLISH),
                        completedKeys = emptySet(),
                        initiallyExpanded = false,
                        onToggleCheck = { key, checked ->
                            toggledKey = key
                            toggledState = checked
                        },
                        onResetChecklist = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("protocol_toggle_${protocol.slug}").performClick()
        composeTestRule.onNodeWithTag("protocol_lang_toggle_${protocol.slug}").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("remedy_check_${protocol.slug}_${firstItem.id}").performScrollTo().performClick()

        assertEquals(protocol.checklistStorageKey(firstItem.id), toggledKey)
        assertTrue(toggledState)
    }

    @Test
    fun cropFamilyHelperDetectsSameFamilyRotationConflict() {
        val tomatoFamily = cropFamilyFor("Tomatoes")
        val potatoFamily = cropFamilyFor("Potatoes")
        val maizeFamily = cropFamilyFor("Maize")
        val beanFamily = cropFamilyFor("Beans")

        assertEquals("Solanaceae", tomatoFamily)
        assertEquals(tomatoFamily, potatoFamily)
        assertEquals("Poaceae", maizeFamily)
        assertEquals("Fabaceae", beanFamily)
        assertNotEquals(maizeFamily, beanFamily)
    }

    @Test
    fun allSevenLanguagesPopulateNewExtendedLocalizationKeys() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStringsExtended.get(lang)
            val values = listOf(
                s.voiceInputDesc,
                s.readAloud,
                s.stopReading,
                s.voiceUnavailable,
                s.photoValidated,
                s.photoFlagged,
                s.photoPending,
                s.rotationWarningTitle,
                s.rotationGoodLabel,
                s.budgetOverTitle,
                s.budgetCautionTitle,
                s.budgetHealthyTitle,
                s.treatmentProtocolTitle,
                s.organicControlLabel,
                s.registeredClassesLabel,
                s.safetyPpeNote,
                s.searchCropsHint,
                s.searchLivestockHint,
                s.searchMarketHint,
                s.searchHealthHint,
                s.offlineReadyBadge,
                s.stepByStepTitle,
                s.remedyChecklistTitle,
                s.showStepsLabel,
                s.hideStepsLabel,
                s.resetChecklistLabel,
                s.diseaseFilterLabel,
                s.pestFilterLabel
            )
            values.forEachIndexed { idx, value ->
                assertTrue("Language ${lang.code} missing extended string at index $idx", value.isNotBlank())
            }
        }
    }

    @Test
    fun migration_10_to_11_addsPhotoValidationColumnsToStoredFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `stored_files` (
                                `objectKey` TEXT NOT NULL,
                                `bucket` TEXT NOT NULL,
                                `fileCategory` TEXT NOT NULL,
                                `mimeType` TEXT NOT NULL,
                                `sizeBytes` INTEGER NOT NULL,
                                `publicUrl` TEXT NOT NULL,
                                `createdAtMillis` INTEGER NOT NULL,
                                PRIMARY KEY(`objectKey`)
                            )
                            """.trimIndent()
                        )
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        try {
            val db = helper.writableDatabase
            AgriDatabase.MIGRATION_10_11.migrate(db)

            db.execSQL(
                """
                INSERT INTO stored_files (objectKey, bucket, fileCategory, mimeType, sizeBytes, publicUrl, createdAtMillis)
                VALUES ('u1/leaf.jpg', 'crop-photos', 'leaf', 'image/jpeg', 12000, '', 1000)
                """.trimIndent()
            )
            db.query("SELECT processingStatus, processingNotes FROM stored_files WHERE objectKey = 'u1/leaf.jpg'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("pending", c.getString(0))
                assertEquals("", c.getString(1))
            }
        } finally {
            helper.close()
        }
    }
}
