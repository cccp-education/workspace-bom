package contracts.runtime

public interface FormationRuntimePort {
    public fun startSession(bootstrap: SessionBootstrap): SessionId

    public fun executeTurn(
        sessionId: SessionId,
        userPrompt: String,
    ): FormationTurn

    public fun endSession(sessionId: SessionId): SessionSummary
}
