package ca.directdemocracycanada.android.feature.polls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapHomeViewTest {

    @Test
    fun `projection origin is the StatCan centre point and north is up`() {
        val origin = CanadaMapParser.project(-91.866667, 63.390675)
        assertEquals(0f, origin.x, 1e-3f)
        assertEquals(0f, origin.y, 1e-3f)
        val toronto = CanadaMapParser.project(-79.38, 43.65)
        val iqaluit = CanadaMapParser.project(-68.52, 63.75)
        assertTrue("Iqaluit is drawn above Toronto", iqaluit.y < toronto.y)
        assertTrue("Toronto is east of the centre meridian", toronto.x > 0)
    }

    @Test
    fun `viewFor centres the box and fits it on screen`() {
        val geometry = CanadaMapGeometry(emptyList(), minX = -400f, maxX = 440f, minY = -390f, maxY = 370f)
        val box = MapBox(-40f, 110f, 220f, 370f) // roughly Ontario
        val w = 1080f
        val h = 1800f
        val (scale, pan) = viewFor(geometry, w, h, box)
        // Same transform the map canvas draws with.
        val base = minOf((w - 24f) / 840f, (h - 24f) / 760f)
        val offX = (w - 840f * base) / 2f
        val offY = (h - 760f * base) / 2f
        fun sx(mx: Float) = ((mx - geometry.minX) * base + offX - w / 2f) * scale + w / 2f + pan.x
        fun sy(my: Float) = ((my - geometry.minY) * base + offY - h / 2f) * scale + h / 2f + pan.y
        assertEquals(w / 2f, sx((box.minX + box.maxX) / 2f), 0.5f)
        assertEquals(h / 2f, sy((box.minY + box.maxY) / 2f), 0.5f)
        assertTrue(sx(box.minX) >= 0f && sx(box.maxX) <= w)
        assertTrue(sy(box.minY) >= 0f && sy(box.maxY) <= h)
        assertTrue("zoomed in", scale > 1f)
    }
}
