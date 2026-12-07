package io.zakkyhidayat.quran.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoldPostureTest {
    // Layar 2208 px lebar dengan engsel 60 px di tengah (1074..1134), minimal satu panel 840 px.
    private fun hinge(vertical: Boolean = true, opaque: Boolean = true, left: Int = 1074, right: Int = 1134, min: Int = 840) =
        verticalHingeOrNull(vertical, opaque, left, right, screenWidthPx = 2208, minPanePx = min)

    @Test
    fun centredOpaqueVerticalHingeSplitsTheScreen() {
        assertEquals(1074 to 1134, hinge())
    }

    @Test
    fun horizontalFoldIsIgnored() {
        assertNull(hinge(vertical = false))
    }

    @Test
    fun transparentCreaseIsIgnored() {
        assertNull(hinge(opaque = false))
    }

    @Test
    fun hingeTooCloseToAnEdgeIsIgnoredSoOnePaneStillFits() {
        assertNull(hinge(left = 500, right = 560))
        assertNull(hinge(left = 1700, right = 1760))
    }

    @Test
    fun emptyOrInvertedBoundsAreIgnored() {
        assertNull(hinge(left = 1100, right = 1100, min = 0))
        assertNull(hinge(left = 1134, right = 1074, min = 0))
    }
}
