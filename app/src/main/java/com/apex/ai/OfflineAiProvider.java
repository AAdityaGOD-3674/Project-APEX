package com.apex.ai;

public final class OfflineAiProvider implements AiProvider {
    @Override
    public AiResponse generate(AiRequest request) throws AiUnavailableException {
        throw new AiUnavailableException(
                "Cloud AI is not configured. Core APEX features remain available offline.");
    }
}
