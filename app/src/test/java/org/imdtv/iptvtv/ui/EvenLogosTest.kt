package org.imdtv.iptvtv.ui

import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class EvenLogosTest {
    private val space = Size(200f, 100f)
    private fun area(w: Float, h: Float) = EvenLogos.computeScaleFactor(Size(w, h), space).let { w * it.scaleX * h * it.scaleY }

    // #207: a square and a 2:1 logo cover the same area; a very wide one still fits the width.
    @Test fun sameAreaWhateverTheShape() {
        assertEquals(area(50f, 50f), area(400f, 200f), 1f)
        assertEquals(200f, 800f * EvenLogos.computeScaleFactor(Size(800f, 100f), space).scaleX, .01f)
    }
}
