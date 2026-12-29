package me.rerere.ai.provider

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*
import kotlinx.serialization.encodeToString
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.util.KeyRequestException
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class NvidiaAttemptHistoryTest {
    private val provider = Uuid.random()

    @Test fun absentAndPartialTokenFieldsAreUnknownNeverEstimated() {
        assertNull(nvidiaReportedUsage(null))
        assertNull(nvidiaReportedUsage(buildJsonObject {
            put("prompt_tokens", -9); put("total_tokens", "unavailable")
        }))
        val partial = nvidiaReportedUsage(buildJsonObject { put("completion_tokens", 12) })!!
        assertNull(partial.input)
        assertEquals(12, partial.output)
        assertNull(partial.total)
        assertEquals(0, nvidiaReportedUsage(buildJsonObject { put("prompt_tokens", 0) })!!.input)
    }

    @Test fun selectedStreamingModelCombinesOnlyReportedFieldsAndKeepsRecoveredFailureLocal() = runBlocking {
        val ledger = NvidiaAttemptLedger()
        val visible = mutableListOf<MessageChunk>()
        nvidiaResponseStream(listOf("first/model", "second/model"),
            usable = { it.id == "text" }, isTerminal = { false },
            onFailure = { _, _ -> }, onSuccess = {},
            trace = { ledger.begin(provider, it) },
        ) { model ->
            if (model.startsWith("first")) flow { throw KeyRequestException(404, "Private error body and secret") }
            else flowOf(
                MessageChunk("text", model, emptyList(), nvidiaReportedUsage = NvidiaReportedUsage(input = 10)),
                MessageChunk("usage", model, emptyList(), nvidiaReportedUsage = NvidiaReportedUsage(output = 4, total = 14))
            )
        }.collect { visible.add(it) }
        assertEquals(listOf("text", "usage"), visible.map { it.id })
        assertEquals(2, ledger.entries.value.size)
        val selected = ledger.entries.value.single { it.selected }
        assertEquals("second/model", selected.modelId)
        assertEquals(NvidiaAttemptOutcome.SUCCEEDED, selected.outcome)
        assertEquals(NvidiaReportedUsage(10, 4, 14), selected.usage)
        val first = ledger.entries.value.single { !it.selected }
        assertEquals(NvidiaAttemptError.NOT_FOUND, first.error)
        assertNull(first.usage)
        assertFalse(Json.encodeToString(ledger.entries.value).contains("secret"))
    }

    @Test fun terminalAndPartialOutputFailuresAreStillDeliveredToChat() = runBlocking {
        for (beforeOutput in listOf(true, false)) {
            val ledger = NvidiaAttemptLedger()
            val attempted = mutableListOf<String>()
            val result = runCatching {
                nvidiaResponseStream<String, String>(listOf("first/model", "second/model"),
                    usable = { it.isNotBlank() }, isTerminal = { beforeOutput },
                    onFailure = { _, _ -> }, onSuccess = {},
                    trace = { ledger.begin(provider, it) },
                ) { model -> flow {
                    attempted.add(model)
                    if (!beforeOutput) emit("visible")
                    throw KeyRequestException(401, "auth")
                } }.toList()
            }
            assertTrue(result.isFailure)
            assertEquals(listOf("first/model"), attempted)
            val failure = ledger.entries.value.single()
            assertEquals(NvidiaAttemptOutcome.FAILED, failure.outcome)
            assertEquals(!beforeOutput, failure.selected)
            assertEquals(NvidiaAttemptError.AUTHORIZATION, failure.error)
        }
    }

    @Test fun streamingTimeoutIsRecordedAndNextModelCanReply() = runBlocking {
        val ledger = NvidiaAttemptLedger()
        val result = nvidiaResponseStream(listOf("slow/model", "fast/model"),
            usable = { it.isNotBlank() }, isTerminal = { false },
            onFailure = { _, _ -> }, onSuccess = {}, firstResponseMs = 35,
            trace = { ledger.begin(provider, it) },
        ) { model -> if (model.startsWith("slow")) flow { awaitCancellation() } else flowOf("answer") }.toList()
        assertEquals(listOf("answer"), result)
        assertEquals(NvidiaAttemptError.TIMEOUT, ledger.entries.value.single { !it.selected }.error)
    }

    @Test fun raceMarksActualWinnerAndCancelledLoserNotFailed() = runBlocking {
        val ledger = NvidiaAttemptLedger()
        val first = Model(modelId = "first/model")
        val second = Model(modelId = "second/model")
        val loserStarted = CompletableDeferred<Unit>()
        val winner = raceNvidiaModels(listOf(first, second),
            trace = { ledger.begin(provider, it.modelId) },
        ) { model ->
            if (model == first) { loserStarted.complete(Unit); awaitCancellation() }
            loserStarted.await()
            "winner"
        }
        assertEquals("winner", winner)
        assertEquals("second/model", ledger.entries.value.single { it.selected }.modelId)
        assertEquals(NvidiaAttemptOutcome.CANCELLED, ledger.entries.value.single { !it.selected }.outcome)
        assertNull(ledger.entries.value.single { !it.selected }.error)
    }

    @Test fun directNvidiaRequestRecordsOneActualModelAndReportedTokens() = runBlocking {
        val ledger = NvidiaAttemptHistory.ledger
        ledger.clear(provider)
        val chunk = MessageChunk("reply", "manual/model", emptyList(),
            nvidiaReportedUsage = NvidiaReportedUsage(total = 22))
        assertEquals(chunk, recordNvidiaDirectResponse(provider, "manual/model", null) { chunk })
        val entry = ledger.entries.value.single { it.providerId == provider.toString() }
        assertEquals(NvidiaAttemptOrigin.DIRECT, entry.origin)
        assertEquals("manual/model", entry.modelId)
        assertNull(entry.usage?.input)
        assertEquals(22, entry.usage?.total)
        ledger.clear(provider)
    }

    @Test fun deletingProviderRemovesHistoryAndRejectsLateCompletion() {
        val ledger = NvidiaAttemptLedger()
        val late = ledger.begin(provider, "late/model")
        ledger.begin(provider, "old/model").finish(NvidiaAttemptOutcome.SUCCEEDED)
        ledger.removeProvider(provider)
        late.finish(NvidiaAttemptOutcome.CANCELLED)
        assertTrue(ledger.entries.value.isEmpty())
    }

    @Test fun localBoundedPersistenceIsScopedClearableAndRejectsSecretLikeModelIds() {
        val ledger = NvidiaAttemptLedger(maxEntries = 3)
        var snapshot = "[]"
        val other = Uuid.random()
        ledger.install(emptyList()) { snapshot = Json.encodeToString(it) }
        ledger.begin(provider, "nvapi-forbidden-secret").finish(NvidiaAttemptOutcome.FAILED)
        assertFalse(snapshot.contains("forbidden-secret"))
        repeat(4) { ledger.begin(provider, "model/$it").finish(NvidiaAttemptOutcome.SUCCEEDED) }
        ledger.begin(other, "other/model").finish(NvidiaAttemptOutcome.SUCCEEDED)
        val reopened = NvidiaAttemptLedger(3)
        reopened.install(Json.decodeFromString<List<NvidiaAttemptEntry>>(snapshot)) { snapshot = Json.encodeToString(it) }
        assertEquals(3, reopened.entries.value.size)
        reopened.clear(provider)
        assertEquals(listOf("other/model"), reopened.entries.value.map { it.modelId })
        assertEquals(1, Json.decodeFromString<List<NvidiaAttemptEntry>>(snapshot).size)
    }
}
