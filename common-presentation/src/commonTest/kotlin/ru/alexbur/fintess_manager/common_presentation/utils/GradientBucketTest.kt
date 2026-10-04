package ru.alexbur.fintess_manager.common_presentation.utils

import ru.alexbur.fintess_manager.common_presentation.AvatarGradient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GradientBucketTest {

    @Test
    fun `computeAvatarGradient is deterministic for same relationshipId`() {
        assertEquals(computeAvatarGradient("42"), computeAvatarGradient("42"))
    }

    @Test
    fun `computeAvatarGradient returns a valid AvatarGradient entry`() {
        assertTrue(computeAvatarGradient("some-relationship-id") in AvatarGradient.entries)
    }
}
