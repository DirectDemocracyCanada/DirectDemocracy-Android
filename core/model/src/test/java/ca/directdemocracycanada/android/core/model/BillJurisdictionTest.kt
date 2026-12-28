package ca.directdemocracycanada.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BillJurisdictionTest {
    /** The API's codes (packages/shared/src/jurisdiction.ts). A missing one hides that legislature's bills. */
    @Test fun `every legislature the API serves is in the menu`() {
        assertEquals(
            setOf(null, "on", "bc", "ab", "mb", "sk", "nl", "qc", "nb"),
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
}
