package com.myastrotalk.domain.profile

/**
 * Describes the application-level result of deleting a saved birth profile.
 */
sealed interface ProfileDeletionOutcome {
    object ActiveProfileDeleted : ProfileDeletionOutcome
    object NonActiveProfileDeleted : ProfileDeletionOutcome
    object ProfileNotFound : ProfileDeletionOutcome
    object DeletionFailed : ProfileDeletionOutcome
}

/**
 * Classifies the repository result without changing application state.
 */
fun classifyProfileDeletion(
    wasActive: Boolean,
    deletionResult: Result<Boolean>
): ProfileDeletionOutcome =
    deletionResult.fold(
        onSuccess = { deleted ->
            when {
                !deleted -> ProfileDeletionOutcome.ProfileNotFound
                wasActive -> ProfileDeletionOutcome.ActiveProfileDeleted
                else -> ProfileDeletionOutcome.NonActiveProfileDeleted
            }
        },
        onFailure = {
            ProfileDeletionOutcome.DeletionFailed
        }
    )
