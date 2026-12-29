package contracts.i18n

/**
 * Contrat N0 — Service de traduction transverse (codebase-gradle N1).
 *
 * Consommé par bakery-gradle (US-I18N-MIG-4), document-gradle, slider-gradle.
 * Implémentations :
 *  - [codebase.i18n.LlmTranslator]     : production, wrap [codebase.koog.llm.LlmProvider]
 *  - [codebase.i18n.FakeLlmTranslator] : tests, déterministe sans réseau/clé API
 *
 * Baby-step : une chaîne source → une chaîne traduite. Pas de batch, pas de
 * glossaire, pas de contexte. Le contrat grossira si un borough en a besoin.
 */
public interface TranslationService {
    public fun translate(request: TranslationRequest): TranslationResult
}

public data class TranslationRequest(
    public val sourceText: String,
    public val sourceLanguage: String,
    public val targetLanguage: String,
) {
    init {
        require(sourceText.isNotBlank()) { "sourceText must not be blank" }
        require(sourceLanguage.isNotBlank()) { "sourceLanguage must not be blank" }
        require(targetLanguage.isNotBlank()) { "targetLanguage must not be blank" }
        require(sourceLanguage != targetLanguage) {
            "sourceLanguage ($sourceLanguage) must differ from targetLanguage ($targetLanguage)"
        }
    }
}

public sealed class TranslationResult {
    public data class Success(
        public val translatedText: String,
    ) : TranslationResult() {
        init {
            require(translatedText.isNotBlank()) { "translatedText must not be blank" }
        }
    }

    /** LLM indisponible, quota dépassé, réseau coupé, etc. */
    public data class Failure(
        public val reason: String,
    ) : TranslationResult()
}
