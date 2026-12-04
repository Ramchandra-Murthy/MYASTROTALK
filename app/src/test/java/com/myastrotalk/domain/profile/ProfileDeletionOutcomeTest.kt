package com.myastrotalk.domain.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileDeletionOutcomeTest {

    @Test
    fun activeProfileDeletionReturnsActiveProfileDeleted() {
        assertEquals(
            ProfileDeletionOutcome.ActiveProfileDeleted,
            classifyProfileDeletion(
                wasActive = true,
                deletionResult = Result.success(true)
            )
        )
    }

    @Test
    fun nonActiveProfileDeletionReturnsNonActiveProfileDeleted() {
        assertEquals(
            ProfileDeletionOutcome.NonActiveProfileDeleted,
            classifyProfileDeletion(
                wasActive = false,
                deletionResult = Result.success(true)
            )
        )
    }

    @Test
    fun unsuccessfulDeletionReturnsProfileNotFound() {
        assertEquals(
            ProfileDeletionOutcome.ProfileNotFound,
            classifyProfileDeletion(
                wasActive = true,
                deletionResult = Result.success(false)
            )
        )
    }

    @Test
    fun repositoryExceptionReturnsDeletionFailed() {
        assertEquals(
            ProfileDeletionOutcome.DeletionFailed,
            classifyProfileDeletion(
                wasActive = true,
                deletionResult = Result.failure(
                    IllegalStateException("Repository failure")
                )
            )
        )
    }
}
