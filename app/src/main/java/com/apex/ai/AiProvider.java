package com.apex.ai;

public interface AiProvider {
    AiResponse generate(AiRequest request) throws AiUnavailableException;

    final class AiRequest {
        public final String prompt;
        public final boolean allowCloudProcessing;

        public AiRequest(String prompt, boolean allowCloudProcessing) {
            this.prompt = prompt;
            this.allowCloudProcessing = allowCloudProcessing;
        }
    }

    final class AiResponse {
        public final String content;

        public AiResponse(String content) {
            this.content = content;
        }
    }

    final class AiUnavailableException extends Exception {
        public AiUnavailableException(String message) {
            super(message);
        }
    }
}
