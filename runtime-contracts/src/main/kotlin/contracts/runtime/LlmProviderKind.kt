package contracts.runtime

public enum class LlmProviderKind {
    OLLAMA_LOCAL,
    OLLAMA_CLOUD,
    GEMINI,
    HUGGINGFACE,
    CUSTOM,
}
