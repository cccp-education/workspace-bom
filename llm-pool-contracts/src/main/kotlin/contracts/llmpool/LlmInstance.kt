package contracts.llmpool

/**
 * Instance LLM exposée via un endpoint HTTP (typiquement Ollama en Docker).
 *
 * Contrairement aux clés API classiques, une instance Ollama Pro utilise
 * une clé SSH montée en volume Docker, sans apiKey.
 *
 * @param id identifiant unique (ex: "ollama-a", "ollama-b")
 * @param baseUrl URL de l'instance (ex: "http://localhost:11437")
 * @param model modèle à utiliser (ex: "gpt-oss:120b-cloud")
 * @param quota configuration de quota pour cette instance
 * @param volumeTag identifiant du volume SSH Docker monté pour cette instance
 *        (ex: "ollama-a", "ollama-b-data"). Ne contient jamais de clé, juste un tag.
 */
public data class LlmInstance(
    public val id: String,
    public val baseUrl: String,
    public val model: String,
    public val quota: QuotaConfig = QuotaConfig(),
    public val volumeTag: String? = null,
)
