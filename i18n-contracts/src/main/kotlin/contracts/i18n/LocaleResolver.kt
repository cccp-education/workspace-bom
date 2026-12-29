package contracts.i18n

import java.util.Locale

public interface LocaleResolver {
    public fun resolve(config: I18nConfig): Locale

    public fun resolveWithFallback(config: I18nConfig): Locale
}
