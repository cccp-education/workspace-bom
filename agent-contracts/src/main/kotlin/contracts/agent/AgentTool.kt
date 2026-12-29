package contracts.agent

public interface AgentTool<TInput, TOutput> {
    public val name: String
    public val description: String

    public suspend fun execute(input: TInput): TOutput

    public fun validate(input: TInput): ValidationOutcome
}
