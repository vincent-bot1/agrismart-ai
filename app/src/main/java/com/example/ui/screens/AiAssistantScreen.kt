package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiAdvisorSpecialty
import com.example.data.local.AiMessageEntity
import com.example.data.local.AppLanguage
import com.example.data.local.FarmerProfile
import com.example.data.neon.NeonConfig
import com.example.i18n.AppStrings
import com.example.i18n.AppStringsExtended
import com.example.ui.components.AgriSubTopBar
import com.example.ui.components.SafetyNoticeCard
import com.example.ui.components.TagPill
import java.util.Locale

@Composable
fun AiAssistantScreen(
    profile: FarmerProfile,
    messages: List<AiMessageEntity>,
    isThinking: Boolean,
    selectedAdvisor: AiAdvisorSpecialty = AiAdvisorSpecialty.LEARNING_TUTOR,
    onSelectAdvisor: (AiAdvisorSpecialty) -> Unit = {},
    onSendQuestion: (String) -> Unit,
    onSaveLesson: (title: String, content: String) -> Unit,
    onToggleAiConsent: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val s = AppStrings.get(profile.language)
    val ext = AppStringsExtended.get(profile.language)
    val isSw = profile.language == AppLanguage.SWAHILI
    var input by remember { mutableStateOf("") }
    var voiceHint by remember { mutableStateOf<String?>(null) }
    var speakingMessageId by remember { mutableStateOf<Long?>(null) }
    val neonConfigured = NeonConfig.isConfigured()

    val ttsLocale = remember(profile.language) {
        when (profile.language) {
            AppLanguage.SWAHILI -> Locale("sw", "KE")
            AppLanguage.FRENCH -> Locale.FRENCH
            AppLanguage.SPANISH -> Locale("es", "ES")
            AppLanguage.PORTUGUESE -> Locale("pt", "BR")
            AppLanguage.ARABIC -> Locale("ar")
            AppLanguage.HINDI -> Locale("hi", "IN")
            AppLanguage.ENGLISH -> Locale.ENGLISH
        }
    }

    val ttsRef = remember { arrayOfNulls<TextToSpeech>(1) }
    DisposableEffect(context, ttsLocale) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = ttsLocale
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { speakingMessageId = null }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { speakingMessageId = null }
                })
            }
        }
        ttsRef[0] = engine
        onDispose {
            engine?.stop()
            engine?.shutdown()
            ttsRef[0] = null
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                input = if (input.isBlank()) spoken else "$input $spoken"
                voiceHint = null
            }
        }
    }

    val quickPrompts = if (isSw) {
        listOf(
            "Jinsi ya kuanza kulima nyanya?",
            "Jinsi ya kuandaa shamba la mahindi?",
            "Mazao gani yanafaa eneo langu la ${profile.region}?",
            "Jinsi ya kuboresha rutuba ya udongo?",
            "Jinsi ya kusimamia umwagiliaji?",
            "Jinsi ya kuanza ufugaji wa kuku?",
            "Jinsi ya kuongeza uzalishaji wa maziwa?",
            "Jinsi ya kusimamia gharama za shamba?"
        )
    } else {
        listOf(
            "How do I start growing tomatoes?",
            "How do I prepare land for maize?",
            "What crops can I grow in ${profile.region}?",
            "How can I improve soil fertility?",
            "How do I manage irrigation?",
            "How do I start poultry farming?",
            "How can I improve milk production?",
            "How do I manage farm expenses?"
        )
    }

    Scaffold(
        topBar = {
            if (onBack != null) {
                AgriSubTopBar(
                    title = s.navAiAssistant,
                    onBack = onBack,
                    actions = {
                        if (messages.isNotEmpty()) {
                            IconButton(onClick = onClearHistory) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear chat")
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            if (!neonConfigured) {
                SafetyNoticeCard(text = s.aiNoticeBanner, isWarning = true)
                Spacer(modifier = Modifier.height(6.dp))
            }
            SafetyNoticeCard(text = s.safetyDisclaimer, isWarning = false)
            Spacer(modifier = Modifier.height(6.dp))

            // 8 Specialized AI Advisors Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiAdvisorSpecialty.entries.forEach { specialty ->
                    FilterChip(
                        selected = selectedAdvisor == specialty,
                        onClick = { onSelectAdvisor(specialty) },
                        label = { Text(if (isSw) specialty.labelSw else specialty.labelEn) },
                        modifier = Modifier.testTag("advisor_chip_${specialty.apiKey}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Farm Context Consent Toggle
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isSw) "Ruhusu AI ikumbuke mazao ya shamba langu" else "Use my Farm Planner crops & tasks as AI context",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            if (isSw) "Vyanzo: KALRO, FAO, Vyuo vya Kilimo" else "Grounded with KALRO, FAO & University Extension Knowledge",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Switch(
                        checked = profile.aiFarmContextConsent,
                        onCheckedChange = onToggleAiConsent,
                        modifier = Modifier.testTag("ai_context_consent_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TagPill(text = "${profile.townLocation}, ${profile.region}")
                TagPill(text = profile.soilType)
                TagPill(text = profile.waterAvailability)
                TagPill(text = if (isSw) "Kiswahili" else "English")
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.SmartToy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (isSw) "Mwalimu wa Kilimo (English & Kiswahili)" else "Interactive Farming Teacher",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    if (isSw) "Uliza maswali ya kilimo, mifugo, udongo au fedha za shamba. Hifadhi majibu muhimu kwenye Maktaba yako ya Mafunzo."
                                    else "Ask any farming question. Receive step-by-step guidance, practical examples, precautions, next lessons, and save useful answers to your personal Learning Library.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(0.92f),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (!isUser) {
                                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(
                                            text = if (isUser) profile.fullName.substringBefore(" ")
                                            else if (msg.isPlaceholderNotice) "AgriSmart Teacher (Sample Preview)"
                                            else "AgriSmart Teacher (Gemini via Neon AI Gateway)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (!isUser) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val isSpeaking = speakingMessageId == msg.id
                                            TextButton(
                                                onClick = {
                                                    val tts = ttsRef[0]
                                                    if (isSpeaking) {
                                                        tts?.stop()
                                                        speakingMessageId = null
                                                    } else if (tts != null) {
                                                        tts.language = ttsLocale
                                                        speakingMessageId = msg.id
                                                        tts.speak(msg.text.take(1500), TextToSpeech.QUEUE_FLUSH, null, "msg_${msg.id}")
                                                    }
                                                },
                                                modifier = Modifier.testTag("ai_tts_button_${msg.id}")
                                            ) {
                                                Icon(
                                                    if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = if (isSpeaking) ext.stopReading else ext.readAloud,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (isSpeaking) ext.stopReading else ext.readAloud, style = MaterialTheme.typography.labelSmall)
                                            }
                                            TextButton(
                                                onClick = {
                                                    val title = msg.text.lineSequence().firstOrNull { it.isNotBlank() }?.take(60) ?: "AI Teacher Note"
                                                    onSaveLesson(title, msg.text)
                                                }
                                            ) {
                                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to learning library", modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (isSw) "Hifadhi" else "Save Lesson", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                                Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                if (isThinking) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isSw) "Mwalimu anaandaa mwongozo..." else "Preparing step-by-step guidance...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { prompt ->
                    AssistChip(
                        onClick = { onSendQuestion(prompt) },
                        label = { Text(prompt, maxLines = 1) }
                    )
                }
            }

            if (voiceHint != null) {
                Text(
                    voiceHint!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, ttsLocale.toLanguageTag())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, ext.voiceInputDesc)
                        }
                        runCatching { speechLauncher.launch(intent) }.onFailure {
                            voiceHint = ext.voiceUnavailable
                        }
                    },
                    modifier = Modifier.testTag("ai_voice_input_button")
                ) {
                    Icon(Icons.Default.Mic, contentDescription = ext.voiceInputDesc)
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(s.askQuestionHint) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_question_input"),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendQuestion(input)
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() && !isThinking,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = s.send)
                }
            }
        }
    }
}
