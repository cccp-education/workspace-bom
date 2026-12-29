package contracts.agent

public interface ContextAssembler {
    public suspend fun assemble(
        intention: String,
        workspaceRoot: String,
    ): AgentState.ContextReady
}

public interface PlanExecutor {
    public suspend fun execute(state: AgentState.Planned): AgentState.Executed

    public suspend fun evaluate(state: AgentState.Executed): AgentState.Evaluated

    public suspend fun replan(state: AgentState.Evaluated): AgentState.Evaluated
}
