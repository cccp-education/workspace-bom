package contracts.runtime

public interface MaterialUpdateResolver {
    public fun fetchLatest(remoteUrl: String): String?

    public fun pull(
        remoteUrl: String,
        targetVersion: String,
    ): MaterialUpdateResult
}
