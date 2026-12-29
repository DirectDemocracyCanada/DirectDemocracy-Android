package ca.directdemocracycanada.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BillJurisdictionTest {
    /** The API's codes (packages/shared/src/jurisdiction.ts). A missing one hides that legislature's bills. */
    @Test fun `every legislature the API serves is in the menu`() {
        assertEquals(
            setOf(null, "on", "bc", "ab", "mb", "sk", "nl", "qc", "nb", "ns", "nt", "nu"),
            BillJurisdiction.menuFor(province = null, postalCode = null).map { it.apiCode }.toSet(),
        )
    }

    @Test fun `New Brunswick bills are told apart from Ontario's`() {
        assertEquals("nb", BillJurisdiction.of("NB Bill 2").apiCode)
        assertEquals("on", BillJurisdiction.of("Bill 2").apiCode)
        assertEquals("NB Bill 2", BillJurisdiction.billLabel("NB Bill 2"))
    }

    @Test fun `New Brunswickers see their own legislature first`() {
        for (menu in listOf(BillJurisdiction.menuFor("New Brunswick", null), BillJurisdiction.menuFor("NB", null), BillJurisdiction.menuFor(null, "E3B 5H1"))) {
            assertEquals(listOf(null, "nb"), menu.take(2).map { it.apiCode })
        }
        assertTrue(BillJurisdiction.of("NB Bill 2").isVisitor("Ontario", null))
    }

    @Test fun `Nova Scotia and the territories keep their own numbers`() {
        assertEquals("ns", BillJurisdiction.of("NS Bill 240").apiCode)
        assertEquals("nt", BillJurisdiction.of("NT Bill 58").apiCode)
        assertEquals("nu", BillJurisdiction.of("NU Bill 9").apiCode)
        for (number in listOf("NS Bill 240", "NT Bill 58", "NU Bill 9", "Bill 114")) {
            assertEquals(number, BillJurisdiction.billLabel(number))
        }
        assertEquals("Bill C-12", BillJurisdiction.billLabel("C-12"))
    }

    @Test fun `Nova Scotians and northerners see their own legislature first`() {
        val homes = listOf(
            "ns" to BillJurisdiction.menuFor("Nova Scotia", null),
            "ns" to BillJurisdiction.menuFor(null, "B3J 1A1"),
            "nt" to BillJurisdiction.menuFor("Northwest Territories", "X1A 2N2"),
            "nt" to BillJurisdiction.menuFor("NT", null),
            "nu" to BillJurisdiction.menuFor("Nunavut", "X0A 0H0"),
        )
        for ((code, menu) in homes) assertEquals(listOf(null, code), menu.take(2).map { it.apiCode })
    }

    /** X covers both territories, so the postal code alone can't say which one. */
    @Test fun `an X postal code alone picks no territory`() {
        assertEquals(null, BillJurisdiction.provinceLegislature(null, "X1A 2N2"))
    }

    @Test fun `a sponsor the legislature did not name is not shown`() {
        assertEquals(null, BillDetailSponsor(name = "Unknown Sponsor").knownName)
        assertEquals(null, BillDetailSponsor(name = " ").knownName)
        assertEquals("Shauna Morgan", BillDetailSponsor(name = "Shauna Morgan").knownName)
    }
}
