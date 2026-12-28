package ca.directdemocracycanada.android

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLinkTest {
    @Test fun `website pages map to app screens`() {
        assertEquals(AppLink.Home, parseAppLink("/"))
        assertEquals(AppLink.Home, parseAppLink("/dashboard"))
        assertEquals(AppLink.Bills, parseAppLink("/bills"))
        assertEquals(AppLink.Brief, parseAppLink("/briefing"))
        assertEquals(AppLink.Mps, parseAppLink("/mp-score"))
        assertEquals(AppLink.Mps, parseAppLink("/my-mp"))
        assertEquals(AppLink.Polls, parseAppLink("/polls"))
        assertEquals(AppLink.Map(null), parseAppLink("/map"))
        assertEquals(AppLink.Account("progress"), parseAppLink("/profile/civic-record"))
        assertEquals(AppLink.Account("settings"), parseAppLink("/settings"))
    }

    @Test fun `bill links keep id case and session`() {
        assertEquals(AppLink.Bill("C-301", null), parseAppLink("/bills/C-301"))
        assertEquals(AppLink.Bill("C-301", "45-1"), parseAppLink("/bills/C-301", session = "45-1"))
        assertEquals(AppLink.Bill("C-301", "45-1"), parseAppLink("/bills/45-1/C-301/"))
    }

    @Test fun `mp and district links open the specific item`() {
        assertEquals(AppLink.Mp("chris-dentremont"), parseAppLink("/mp/chris-dentremont"))
        assertEquals(AppLink.Map("kelowna"), parseAppLink("/district/kelowna"))
    }

    @Test fun `web-only pages are not handled`() {
        assertEquals(null, parseAppLink("/privacy"))
        assertEquals(null, parseAppLink("/delete-account"))
        assertEquals(null, parseAppLink("/mp/chris-dentremont/claim"))
        assertEquals(null, parseAppLink("/mp-score/methodology"))
    }

    @Test fun `custom scheme host counts as the first segment`() {
        assertEquals(AppLink.Polls, parseAppLink("/polls"))
        assertEquals(AppLink.Home, parseAppLink("/home"))
    }
}
