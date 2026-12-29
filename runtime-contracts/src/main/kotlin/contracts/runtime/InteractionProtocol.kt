package contracts.runtime

public interface InteractionProtocol {
    public fun nextTurn(current: FormationTurn): FormationTurn?
}
