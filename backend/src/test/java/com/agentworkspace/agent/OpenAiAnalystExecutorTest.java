package com.agentworkspace.agent;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OpenAiAnalystExecutorTest {
    @Test
    void inputMentionsJsonAndPreservesTheUserRequest() {
        String request = "Create a project brief";

        String input = OpenAiAnalystExecutor.jsonInput(request);

        assertTrue(input.toLowerCase().contains("json"));
        assertTrue(input.endsWith(request));
    }
}
