package contracts.i18n

public data class OllamaConfig(
    public val deviceKeys: List<OllamaDeviceKey> = emptyList(),
    public val model: String = "gemma4:31b-cloud",
    public val portStart: Int = 11437,
    public val portEnd: Int = 11465,
    public val timeoutSeconds: Long = 300,
) {
    init {
        require(model.isNotBlank()) { "model must not be blank" }
        require(portStart >= 11437) { "portStart must be >= 11437" }
        require(portEnd <= 11465) { "portEnd must be <= 11465" }
        require(portStart <= portEnd) { "portStart must be <= portEnd" }
        require(timeoutSeconds > 0) { "timeoutSeconds must be > 0" }
    }

    public val isConfigured: Boolean get() = deviceKeys.isNotEmpty()

    public val portRange: IntRange get() = portStart..portEnd

    public fun baseUrls(): List<String> = portRange.map { port -> "http://localhost:$port" }
}
