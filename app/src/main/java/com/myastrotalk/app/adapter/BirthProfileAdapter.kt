package com.myastrotalk.app.adapter

import com.myastrotalk.app.BirthProfile
import com.myastrotalk.domain.profile.SavedBirthProfile

/**
 * Maps the validated saved-profile contract to the existing astrology engine
 * input. This adapter deliberately contains no chart or astrology rules.
 */
object BirthProfileAdapter {
    fun toBirthProfile(profile: SavedBirthProfile): BirthProfile =
        BirthProfile(
            fullName = profile.fullName,
            year = profile.dateOfBirth.year,
            month = profile.dateOfBirth.monthValue,
            day = profile.dateOfBirth.dayOfMonth,
            hour = profile.timeOfBirth.hour,
            minute = profile.timeOfBirth.minute,
            utcOffsetHours = profile.utcOffsetHours,
            placeName = profile.placeName,
            latitude = profile.latitude,
            longitude = profile.longitude
        )
}
