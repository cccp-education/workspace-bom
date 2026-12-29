package contracts.i18n

import java.util.Locale

public interface MessageBundle {
    public fun get(
        key: String,
        locale: Locale,
    ): String?

    public fun keys(): Set<String>

    public fun locale(): Locale
}
