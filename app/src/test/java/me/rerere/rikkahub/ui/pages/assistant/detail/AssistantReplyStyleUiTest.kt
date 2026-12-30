package me.rerere.rikkahub.ui.pages.assistant.detail

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.QuickSettingsCache
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.datastore.testSecureStore
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.ReplyStyle
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AssistantReplyStyleUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val appScope = AppScope()

    @Before fun setUp() {
        val context = compose.activity.applicationContext
        val store = SettingsStore(context, appScope, QuickSettingsCache(context),
            SecretKeyManager(testSecureStore()), StandardTestDispatcher())
        startKoin { modules(module { single { store } }) }
    }

    @After fun tearDown() {
        appScope.cancel()
        stopKoin()
    }

    @Test fun simplifiedCharacterMenuShowsOnlyProfileModelsAndMemory() {
        val selected = mutableListOf<String>()
        compose.setContent {
            CompositionLocalProvider(LocalSettings provides Settings()) {
                MaterialTheme {
                    Column {
                        AssistantDetailNavigationCards(
                            onNavigateToProfile = { selected.add("profile") },
                            onNavigateToModel = { selected.add("model") },
                            onNavigateToMemory = { selected.add("memory") },
                        )
                    }
                }
            }
        }
        val activity = compose.activity
        val visible = listOf(R.string.assistant_detail_profile, R.string.assistant_detail_models, R.string.assistant_page_tab_memory)
        visible.forEach { compose.onNodeWithText(activity.getString(it)).performClick() }
        compose.runOnIdle { assertEquals(listOf("profile", "model", "memory"), selected) }
        listOf(R.string.assistant_page_tab_prompt, R.string.context_management_title,
            R.string.assistant_detail_tools_search, R.string.assistant_detail_ui_customization,
            R.string.assistant_detail_advanced).forEach {
            compose.onNodeWithText(activity.getString(it)).assertDoesNotExist()
        }
    }

    @Test fun responseStyleRemainsReachableFromTheRetainedModelsPage() {
        val initial = Assistant(name = "Fixture", systemPrompt = "Keep this prompt.", enableMemory = true,
            enableRecentChatsReference = true)
        var assistant by mutableStateOf(initial)
        compose.setContent {
            val nav = rememberNavController()
            CompositionLocalProvider(LocalSettings provides Settings(), LocalNavController provides nav) {
                MaterialTheme {
                    AssistantModelSubPage(
                        assistant = assistant, providers = emptyList(), ttsProviders = emptyList(),
                        onReplyStyleChanged = { assistant = assistant.copy(replyStyle = it) },
                    )
                }
            }
        }
        val activity = compose.activity
        compose.onNodeWithText(activity.getString(R.string.reply_style_adaptive)).performScrollTo().performClick()
        compose.onNodeWithText(activity.getString(R.string.reply_style_concise)).performClick()
        compose.runOnIdle { assertEquals(initial.copy(replyStyle = ReplyStyle.CONCISE), assistant) }
    }

    @Test fun profileShowsOnlyExplicitRevocationForPreviouslyEnabledCapabilities() {
        var assistant by mutableStateOf(Assistant(name = "Fixture", systemPrompt = "Keep", enableMemory = true))
        val original = assistant
        compose.setContent {
            CompositionLocalProvider(LocalSettings provides Settings()) {
                MaterialTheme {
                    ExistingCharacterAccessControls(
                        assistant = assistant,
                        onStopAutomaticMessages = { assistant = assistant.copy(enableSpontaneous = false) },
                        onDisableToolAccess = { assistant = assistant.copy(localTools = emptyList(), mcpServers = emptySet()) },
                    )
                }
            }
        }
        val activity = compose.activity
        val stop = activity.getString(R.string.assistant_detail_stop_messages)
        val disable = activity.getString(R.string.assistant_detail_disable_tools)
        compose.onNodeWithText(stop).assertDoesNotExist()
        compose.onNodeWithText(disable).assertDoesNotExist()
        compose.runOnIdle {
            assistant = assistant.copy(enableSpontaneous = true,
                localTools = listOf(me.rerere.rikkahub.data.ai.tools.LocalToolOption.PhoneUse))
        }
        compose.onNodeWithText(stop).performClick()
        compose.onNodeWithText(disable).performClick()
        compose.runOnIdle { assertEquals(original, assistant) }
    }

    @Test fun rapidStyleChangeBackSupersedesTheInFlightWrite() {
        val initial = Assistant(name = "Generical")
        val holder = PromptDraftHolder(initial)
        val changes = mutableListOf<ReplyStyle>()
        for (style in listOf(ReplyStyle.CONCISE, ReplyStyle.ADAPTIVE)) {
            holder.setReplyStyle(style)
            holder.flush(null, initial) { changes.add(it.replyStyle) }
        }
        assertEquals(listOf(ReplyStyle.CONCISE, ReplyStyle.ADAPTIVE), changes)
    }

    @Test fun olderAssistantCanChangeStyleWithoutLosingItsEditedPrompt() {
        // Existing settings/backups have no replyStyle. Test the real picker rather than a view model setter.
        var assistant by mutableStateOf(JsonInstant.decodeFromString(Assistant.serializer(), """{"name":"Generical"}"""))
        assertEquals(ReplyStyle.ADAPTIVE, assistant.replyStyle)
        compose.setContent {
            CompositionLocalProvider(LocalSettings provides Settings()) {
                MaterialTheme {
                    Surface(Modifier.fillMaxSize()) {
                        AssistantPromptSubPageContent(assistant = assistant, onUpdate = { assistant = it })
                    }
                }
            }
        }
        val activity = compose.activity
        val persona = "Use Hindi; never rewrite the raw JSON."
        compose.onNodeWithContentDescription(activity.getString(R.string.assistant_page_system_prompt))
            .performScrollTo().performTextReplacement(persona)
        compose.onNodeWithText(activity.getString(R.string.reply_style_adaptive)).performScrollTo().performClick()
        compose.onNodeWithText(activity.getString(R.string.reply_style_concise)).performClick()
        compose.waitForIdle()
        val saved = JsonInstant.encodeToString(Assistant.serializer(), assistant)
        val restored = JsonInstant.decodeFromString(Assistant.serializer(), saved)
        assertEquals(persona, restored.systemPrompt)
        assertEquals(ReplyStyle.CONCISE, restored.replyStyle)
        compose.onNodeWithText(activity.getString(R.string.reply_style_concise)).performScrollTo().performClick()
        compose.onNodeWithText(activity.getString(R.string.reply_style_model_default)).performClick()
        compose.waitForIdle()
        assertEquals(ReplyStyle.MODEL_DEFAULT, assistant.replyStyle)
        assertEquals(persona, assistant.systemPrompt)
    }
}
