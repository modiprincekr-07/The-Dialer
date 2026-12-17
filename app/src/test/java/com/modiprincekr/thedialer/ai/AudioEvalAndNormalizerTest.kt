package com.modiprincekr.thedialer.ai

import com.modiprincekr.thedialer.ai.audio.AudioEvaluationTracker
import com.modiprincekr.thedialer.ai.audio.TargetSpeechLanguage
import com.modiprincekr.thedialer.ai.audio.TextNormalizerAndCorrectionDict
import com.modiprincekr.thedialer.ai.audio.VocabularyCorrectionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEvalAndNormalizerTest {

    @Test
    fun werAndCerComputeExactDistances() {
        assertEquals(0f, AudioEvaluationTracker.computeWerPercent("hamar naam prince", "Hamar naam Prince!"), 0.01f)
        // 1 substituted word out of 4 = 25%
        assertEquals(25f, AudioEvaluationTracker.computeWerPercent("aaj baithak paanch baje", "aaj baithak char baje"), 0.01f)
        assertEquals(0f, AudioEvaluationTracker.computeCerPercent("abc", "ABC"), 0.01f)
    }

    @Test
    fun filtersWhisperSilenceHallucinationsAndAppliesKhorthaRules() {
        val hallucination = TextNormalizerAndCorrectionDict.normalizeAndApplyRulesPure(
            rawText = "Thank you for watching.",
            language = TargetSpeechLanguage.KHORTHA,
            rules = emptyList(),
            noSpeechProb = 0.85f,
            confidence = 0.4f
        )
        assertTrue(hallucination.hallucinationFiltered)
        assertEquals("", hallucination.cleanedText)

        val rule = VocabularyCorrectionEntity(
            correctionId = "test_rule",
            spokenPhrase = "hum ar",
            normalizedSpoken = "hum ar",
            correctedPhrase = "hamar",
            languageCode = "khortha",
            isEnabled = true
        )
        val corrected = TextNormalizerAndCorrectionDict.normalizeAndApplyRulesPure(
            rawText = "hum ar ghar bokaro hai",
            language = TargetSpeechLanguage.KHORTHA,
            rules = listOf(rule)
        )
        assertFalse(corrected.hallucinationFiltered)
        assertEquals("hamar ghar bokaro hai", corrected.cleanedText)
        assertTrue(corrected.correctionsApplied.isNotEmpty())
    }
}
