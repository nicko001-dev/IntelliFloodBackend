package com.intelliflood;

import com.intelliflood.service.MessageGuardrails;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MessageGuardrailsTest {

    private final MessageGuardrails guardrails = new MessageGuardrails();

    private MessageGuardrails.AlertContext ctx() {
        return new MessageGuardrails.AlertContext(
                "Riviera", "Cocody", "Canal Riviera", "rouge",
                85.0, 85.0, 3.2, 60.0, "forte", false
        );
    }

    @Test
    void rejectsEvacuationOrder() {
        String err = guardrails.validateAiOutput(ctx(), "Alerte Riviera 85 %, évacuez immédiatement.", "ONPC Riviera 85 %");
        assertNotNull(err);
        assertTrue(err.contains("évacuation"));
    }

    @Test
    void rejectsInventedNumbers() {
        String err = guardrails.validateAiOutput(ctx(), "Alerte Riviera 99 %.", "ONPC Riviera 85 %");
        assertNotNull(err);
        assertTrue(err.contains("99"));
    }

    @Test
    void acceptsValidMessagesAndConvertsToGsm7() {
        var msgs = guardrails.fallbackMessages(ctx());
        assertNull(guardrails.validateAiOutput(ctx(), msgs.habitants(), msgs.onpc()));
        String sms = guardrails.toSmsText("Alerte — œil vigilant…", 160);
        assertTrue(sms.length() <= 160);
        assertFalse(sms.contains("œ"));
    }
}
