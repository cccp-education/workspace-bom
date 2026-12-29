package contracts.llmpool

/**
 * Contrat N0 pour un pool d'instances LLM avec rotation automatique sur quota exceeded.
 *
 * Implémenté côté N1 (codebase-gradle, graphify-gradle) avec la logique de rotation.
 * Ce contrat définit uniquement l'interface abstraite.
 *
 * Pattern : adapté du ApiKeyPool de graphify-gradle, généralisé pour instances HTTP.
 */
public interface LlmInstancePool {
    /** Nombre d'instances dans le pool */
    public fun size(): Int

    /** Toutes les instances */
    public fun instances(): List<LlmInstance>

    /** Prochaine instance disponible (rotation si l'actuelle est en dépassement quota) */
    public fun nextInstance(): LlmInstance

    /** Vrai si le quota de cette instance est dépassé (seuil dépassé) */
    public fun isQuotaExceeded(instance: LlmInstance): Boolean

    /** Reset tous les compteurs */
    public fun resetUsage()
}
