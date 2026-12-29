package contracts.runtime

public interface SessionMemoryContract {
    public fun save(profile: LearnerProfile)

    public fun load(
        learnerId: String,
        formationId: String,
    ): LearnerProfile?
}
