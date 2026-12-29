package contracts.runtime

public sealed interface MaterialUpdateResult {
    public object UpToDate : MaterialUpdateResult

    public data class Updated(
        val targetVersion: String,
    ) : MaterialUpdateResult

    public data class Error(
        val message: String,
    ) : MaterialUpdateResult
}
