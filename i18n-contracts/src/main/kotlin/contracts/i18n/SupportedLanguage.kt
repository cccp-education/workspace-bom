package contracts.i18n

public data class SupportedLanguage(
    public val code: String,
    public val name: String,
    public val nativeName: String,
    public val rtl: Boolean = false,
    public val localeTag: String = code,
)
