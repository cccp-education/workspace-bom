package contracts.i18n

public data class I18nConfig(
    public val activeLanguage: String = "fr",
    public val supportedLanguages: List<String> = listOf("fr"),
    public val fallbackLanguage: String = "en",
) {
    public fun validate(): I18nValidationResult {
        if (activeLanguage !in supportedLanguages) {
            return I18nValidationResult.Invalid(
                "Active language '$activeLanguage' is not in supported languages: $supportedLanguages",
            )
        }
        if (fallbackLanguage !in supportedLanguages) {
            return I18nValidationResult.Invalid(
                "Fallback language '$fallbackLanguage' is not in supported languages: $supportedLanguages",
            )
        }
        return I18nValidationResult.Valid
    }
}

public sealed class I18nValidationResult {
    public data object Valid : I18nValidationResult()

    public data class Invalid(
        public val message: String,
    ) : I18nValidationResult()
}
