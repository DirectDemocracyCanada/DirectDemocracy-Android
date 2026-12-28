package ca.directdemocracycanada.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Same cases as the website's `slugifyMp` (apps/web/lib/slugify.ts), so MP links match. */
class SlugifyMpTest {
    @Test fun `matches the website slug rule`() {
        assertEquals("chris-dentremont", slugifyMp("Chris d'Entremont"))
        assertEquals("chris-dentremont", slugifyMp("Chris d’Entremont"))
        assertEquals("david-j-mcguinty", slugifyMp("David J. McGuinty"))
        assertEquals("helene-laverdiere", slugifyMp("Hélène  Laverdière"))
        assertEquals("dan-albas", slugifyMp(" Dan Albas "))
    }
}
