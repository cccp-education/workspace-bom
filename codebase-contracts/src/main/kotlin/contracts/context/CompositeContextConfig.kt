package contracts.context

/**
 * Configuration du budget token pour le contexte composite.
 * Source unique de vérité N0 pour tous les boroughs N1/N2.
 */
public data class CompositeContextConfig(
    public val totalTokenBudget: Int = 8000,
    public val budgetEagerLazy: Double = 0.40,
    public val budgetRag: Double = 0.30,
    public val budgetGraphify: Double = 0.20,
    public val budgetDocs: Double = 0.10,
    public val budgetOverhead: Double = 0.0,
) {
    init {
        val sum = budgetEagerLazy + budgetRag + budgetGraphify + budgetDocs + budgetOverhead
        require(kotlin.math.abs(sum - 1.0) < 0.001) { "Token budget must sum to 1.0, got $sum" }
    }

    public val eagerLazyTokens: Int get() = (totalTokenBudget * budgetEagerLazy).toInt()
    public val ragTokens: Int get() = (totalTokenBudget * budgetRag).toInt()
    public val graphifyTokens: Int get() = (totalTokenBudget * budgetGraphify).toInt()
    public val docsTokens: Int get() = (totalTokenBudget * budgetDocs).toInt()
    public val overheadTokens: Int get() = (totalTokenBudget * budgetOverhead).toInt()
}
