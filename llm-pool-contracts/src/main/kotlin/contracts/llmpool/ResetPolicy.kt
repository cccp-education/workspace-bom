package contracts.llmpool

/**
 * Politique de réinitialisation de quota.
 */
public enum class ResetPolicy {
    DAILY,
    WEEKLY,
    MONTHLY,
    NEVER,
    MANUAL,
}
