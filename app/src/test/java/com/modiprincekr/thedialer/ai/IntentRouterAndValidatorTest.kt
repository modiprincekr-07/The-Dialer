package com.modiprincekr.thedialer.ai

import com.modiprincekr.thedialer.ai.core.ActionValidator
import com.modiprincekr.thedialer.ai.core.AiIntentCategory
import com.modiprincekr.thedialer.ai.core.IntentRouter
import com.modiprincekr.thedialer.ai.core.ToolCallRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntentRouterAndValidatorTest {

    @Test
    fun greetingsAndShortTokensDoNotTriggerContactLookup() {
        val singleChar = IntentRouter.route("i")
        assertNotEquals(AiIntentCategory.DATA_LOOKUP, singleChar.category)
        assertTrue(singleChar.fastToolName != "contact.search")

        val greeting = IntentRouter.route("hello how are you?")
        assertEquals(AiIntentCategory.GREETING, greeting.category)
        assertTrue(greeting.fastToolName != "contact.search")
    }

    @Test
    fun hinglishStatusFollowUpRoutesToActionStatusNotContacts() {
        val followUp = IntentRouter.route("sms kiya?")
        assertEquals(AiIntentCategory.ACTION_STATUS_QUERY, followUp.category)
        assertEquals("action.status", followUp.fastToolName)
    }

    @Test
    fun explicitContactLookupRoutesCleanlyWithoutHijackingQuestions() {
        val question = IntentRouter.route("How much time is left for mother's birthday?")
        assertEquals(AiIntentCategory.BIRTHDAY, question.category)
        assertEquals("memory.query", question.fastToolName)

        val contactQuery = IntentRouter.route("phone number of Rahul")
        assertEquals(AiIntentCategory.DATA_LOOKUP, contactQuery.category)
        assertEquals("contact.search", contactQuery.fastToolName)
    }

    @Test
    fun idempotencyKeyGenerationIsDeterministic() {
        val req1 = ToolCallRequest(
            toolName = "sms.send",
            args = mapOf("target" to "Rahul", "message" to "On my way")
        )
        val req2 = ToolCallRequest(
            toolName = "sms.send",
            args = mapOf("message" to "On my way", "target" to "Rahul")
        )
        val out1 = ActionValidator.ensureIdempotencyKey(req1)
        val out2 = ActionValidator.ensureIdempotencyKey(req2)
        assertTrue(out1.idempotencyKey.isNotBlank())
        assertEquals(out1.idempotencyKey, out2.idempotencyKey)
    }
}
