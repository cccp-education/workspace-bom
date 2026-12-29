package contracts.context

/**
 * Types de canaux de contexte.
 * Correspond aux 5 variants de la sealed class ContextChannel.
 */
public enum class ChannelType { EAGER, RAG, GRAPHIFY, RESOURCE, DOCS }

/**
 * Canal de contexte — sealed class 5 variants.
 * Source unique de vérité N0 pour tous les boroughs N1/N2.
 */
public sealed class ContextChannel(
    public val source: String,
    public val content: String,
) {
    /** Type du canal dérivé du source */
    public val type: ChannelType get() =
        when (this) {
            is Eager -> ChannelType.EAGER
            is Rag -> ChannelType.RAG
            is Graphify -> ChannelType.GRAPHIFY
            is Resource -> ChannelType.RESOURCE
            is Docs -> ChannelType.DOCS
        }

    public abstract val budgetProportion: Double
    public abstract val name: String
    public abstract val description: String

    public val contentNonEmpty: Boolean get() = content.isNotBlank()

    public fun isNotEmpty(): Boolean = contentNonEmpty

    public fun withContent(newContent: String): ContextChannel =
        when (this) {
            is Eager -> Eager(newContent)
            is Rag -> Rag(newContent)
            is Graphify -> Graphify(newContent)
            is Resource -> Resource(newContent)
            is Docs -> Docs(newContent)
        }

    /** Section header utilisé dans l'assemblage composite */
    public open val sectionHeader: String get() = ""

    /** Contexte chargé immédiatement (fichiers .adoc EAGER) */
    public data class Eager(
        val contentOnly: String = "",
    ) : ContextChannel("EAGER", contentOnly) {
        override val budgetProportion: Double get() = 0.40
        override val name: String get() = "EAGER/LAZY"
        override val description: String get() = "Gouvernance déterministe (.adoc)"
        override val sectionHeader: String get() = "RÈGLES_EAGER"
        public constructor(
            content: String,
            @Suppress("UNUSED_PARAMETER") dummy: Unit = Unit,
        ) : this(content)
    }

    /** Contexte extrait du RAG pgvector (similarité sémantique) */
    public data class Rag(
        val contentOnly: String = "",
    ) : ContextChannel("RAG", contentOnly) {
        override val budgetProportion: Double get() = 0.30
        override val name: String get() = "RAG/pgvector"
        override val description: String get() = "Similarité vectorielle (pgvector)"
        override val sectionHeader: String get() = "CONTEXTE_RAG"
    }

    /** Contexte extrait du graphe de dépendances Graphify */
    public data class Graphify(
        val contentOnly: String = "",
    ) : ContextChannel("Graphify", contentOnly) {
        override val budgetProportion: Double get() = 0.20
        override val name: String get() = "Graphify"
        override val description: String get() = "Relations structurelles (graphe)"
        override val sectionHeader: String get() = "RELATIONS_GRAPHIFY"
    }

    /** Contexte chargé à la demande (fichiers LAZY) */
    public data class Resource(
        val contentOnly: String = "",
    ) : ContextChannel("Resource", contentOnly) {
        override val budgetProportion: Double get() = 0.10
        override val name: String get() = "Ressources"
        override val description: String get() = "Mémoire froide (sur demande)"
        override val sectionHeader: String get() = "RESSOURCES_COLD"
    }

    /** Contexte documentaire — résultats de la recherche vectorielle codex (corpus AFNOR, REAC, manuels) */
    public data class Docs(
        val contentOnly: String = "",
    ) : ContextChannel("Docs", contentOnly) {
        override val budgetProportion: Double get() = 0.10
        override val name: String get() = "Codex/Docs"
        override val description: String get() = "Corpus documentaire (codex pgvector)"
        override val sectionHeader: String get() = "CONTEXTE_DOCS"
    }

    public companion object {
        public fun all(): List<ContextChannel> =
            listOf(
                Eager(),
                Rag(),
                Graphify(),
                Resource(),
                Docs(),
            )

        public fun estimateTokens(text: String): Int = (text.length / 3.5).toInt().coerceAtLeast(1)

        /** Token budget par défaut utilisé pour les calculs tronqués. */
        public const val DEFAULT_TOKEN_BUDGET: Int = 8000
    }

    /**
     * Tronque ce canal au nombre de tokens maximum spécifié.
     * Ne modifie pas le contenu si déjà en-dessous du budget.
     */
    public fun truncateToTokens(maxTokens: Int): ContextChannel {
        val lines = content.lines()
        val truncated =
            lines
                .fold("" to 0) { (acc, count), line ->
                    val lineTokens = estimateTokens(line)
                    if (count + lineTokens <= maxTokens) {
                        (acc + line + "\n") to (count + lineTokens)
                    } else {
                        acc to count
                    }
                }.first
        return when (this) {
            is Eager -> Eager(truncated)
            is Rag -> Rag(truncated)
            is Graphify -> Graphify(truncated)
            is Resource -> Resource(truncated)
            is Docs -> Docs(truncated)
        }
    }
}

/**
 * Budget token proportionnel 40/30/20/10.
 * Les valeurs (eager, rag, graphify, docs, resource) sont des fractions (0.0–1.0) qui doivent sommer à 1.0.
 * Les propriétés `*Tokens` calculent le nombre de tokens à partir du budget total.
 */
public data class ChannelBudget(
    public val totalTokenBudget: Int = ContextChannel.DEFAULT_TOKEN_BUDGET,
    public val budgetEager: Double = 0.40,
    public val budgetRag: Double = 0.30,
    public val budgetGraphify: Double = 0.20,
    public val budgetDocs: Double = 0.10,
    public val budgetResource: Double = 0.0,
) {
    init {
        val sum = budgetEager + budgetRag + budgetGraphify + budgetDocs + budgetResource
        require(kotlin.math.abs(sum - 1.0) < 0.001) { "ChannelBudget must sum to 1.0, got $sum" }
    }

    public val eagerTokens: Int get() = (totalTokenBudget * budgetEager).toInt()
    public val ragTokens: Int get() = (totalTokenBudget * budgetRag).toInt()
    public val graphifyTokens: Int get() = (totalTokenBudget * budgetGraphify).toInt()
    public val docsTokens: Int get() = (totalTokenBudget * budgetDocs).toInt()
    public val resourceTokens: Int get() = (totalTokenBudget * budgetResource).toInt()

    public fun tokensFor(type: ChannelType): Int =
        when (type) {
            ChannelType.EAGER -> eagerTokens
            ChannelType.RAG -> ragTokens
            ChannelType.GRAPHIFY -> graphifyTokens
            ChannelType.DOCS -> docsTokens
            ChannelType.RESOURCE -> resourceTokens
        }

    public fun tokensFor(channel: ContextChannel): Int = tokensFor(channel.type)

    public fun applyBudget(channels: List<ContextChannel>): List<ContextChannel> {
        val tokenCounts = listOf(eagerTokens, ragTokens, graphifyTokens, docsTokens, resourceTokens)
        return channels.zip(tokenCounts) { channel, maxTokens ->
            channel.truncateToTokens(maxTokens)
        }
    }

    public companion object {
        public fun fromConfig(config: CompositeContextConfig): ChannelBudget =
            ChannelBudget(
                totalTokenBudget = config.totalTokenBudget,
                budgetEager = config.budgetEagerLazy,
                budgetRag = config.budgetRag,
                budgetGraphify = config.budgetGraphify,
                budgetDocs = config.budgetDocs,
                budgetResource = config.budgetOverhead,
            )
    }
}
