package com.myastrotalk.domain.profile

import java.util.UUID

/**
 * Stable identity for a saved birth profile.
 *
 * IDs are generated once when a profile is created and retained when it is edited.
 */
@JvmInline
value class BirthProfileId private constructor(val value: String) {
    companion object {
        fun generate(): BirthProfileId = BirthProfileId(UUID.randomUUID().toString())

        /**
         * Reconstitutes an existing canonical UUID without changing its identity.
         * Invalid or non-canonical values are rejected rather than silently replaced.
         */
        fun from(value: String): BirthProfileId {
            val parsed = UUID.fromString(value)
            require(parsed.toString() == value.lowercase()) {
                "Birth profile ID must be a canonical UUID"
            }
            return BirthProfileId(value)
        }
    }
}
