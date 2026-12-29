package ca.directdemocracycanada.android.core.model

/**
 * Direct Kotlin port of iOS BillJurisdiction.swift & CanadianProvince mapping.
 * Federal plus every provincial and territorial legislature the API serves.
 */
enum class BillJurisdiction(
    val apiCode: String?,
    val label: String,
    val fullName: String,
    val placeName: String,
    val houseName: String,
    val affectsLine: String,
    val officialSourceName: String,
    val tintHex: Long,
) {
    FEDERAL(
        apiCode = null,
        label = "Federal",
        fullName = "Federal",
        placeName = "Ottawa",
        houseName = "Parliament",
        affectsLine = "Affects everyone in Canada",
        officialSourceName = "LEGISinfo — Parliament of Canada",
        tintHex = 0xFFFF3B30,
    ),
    ONTARIO(
        apiCode = "on",
        label = "Ontario",
        fullName = "Ontario",
        placeName = "Ontario",
        houseName = "Queen's Park",
        affectsLine = "Affects people in Ontario",
        officialSourceName = "ola.org — Legislative Assembly of Ontario",
        tintHex = 0xFF007AFF,
    ),
    BRITISH_COLUMBIA(
        apiCode = "bc",
        label = "B.C.",
        fullName = "British Columbia",
        placeName = "B.C.",
        houseName = "Victoria",
        affectsLine = "Affects people in B.C.",
        officialSourceName = "leg.bc.ca — Legislative Assembly of B.C.",
        tintHex = 0xFF34C759,
    ),
    ALBERTA(
        apiCode = "ab",
        label = "Alberta",
        fullName = "Alberta",
        placeName = "Alberta",
        houseName = "Edmonton",
        affectsLine = "Affects people in Alberta",
        officialSourceName = "assembly.ab.ca — Legislative Assembly of Alberta",
        tintHex = 0xFF30B0C7,
    ),
    MANITOBA(
        apiCode = "mb",
        label = "Manitoba",
        fullName = "Manitoba",
        placeName = "Manitoba",
        houseName = "Winnipeg",
        affectsLine = "Affects people in Manitoba",
        officialSourceName = "gov.mb.ca — Legislative Assembly of Manitoba",
        tintHex = 0xFF5856D6,
    ),
    SASKATCHEWAN(
        apiCode = "sk",
        label = "Saskatchewan",
        fullName = "Saskatchewan",
        placeName = "Saskatchewan",
        houseName = "Regina",
        affectsLine = "Affects people in Saskatchewan",
        officialSourceName = "legassembly.sk.ca — Legislative Assembly of Saskatchewan",
        tintHex = 0xFFFF9500,
    ),
    NEWFOUNDLAND_AND_LABRADOR(
        apiCode = "nl",
        label = "N.L.",
        fullName = "Newfoundland and Labrador",
        placeName = "Newfoundland and Labrador",
        houseName = "St. John's",
        affectsLine = "Affects people in Newfoundland and Labrador",
        officialSourceName = "assembly.nl.ca — House of Assembly of Newfoundland and Labrador",
        tintHex = 0xFFA2845E,
    ),
    QUEBEC(
        apiCode = "qc",
        label = "Quebec",
        fullName = "Quebec",
        placeName = "Quebec",
        houseName = "National Assembly",
        affectsLine = "Affects people in Quebec",
        officialSourceName = "assnat.qc.ca — National Assembly of Québec",
        tintHex = 0xFFFF2D55,
    ),
    NEW_BRUNSWICK(
        apiCode = "nb",
        label = "New Brunswick",
        fullName = "New Brunswick",
        placeName = "New Brunswick",
        houseName = "Fredericton",
        affectsLine = "Affects people in New Brunswick",
        officialSourceName = "legnb.ca — Legislative Assembly of New Brunswick",
        tintHex = 0xFF00C7BE,
    ),
    NOVA_SCOTIA(
        apiCode = "ns",
        label = "Nova Scotia",
        fullName = "Nova Scotia",
        placeName = "Nova Scotia",
        houseName = "Halifax",
        affectsLine = "Affects people in Nova Scotia",
        officialSourceName = "nslegislature.ca — Nova Scotia House of Assembly",
        tintHex = 0xFFAF52DE,
    ),
    NORTHWEST_TERRITORIES(
        apiCode = "nt",
        label = "N.W.T.",
        fullName = "Northwest Territories",
        placeName = "Northwest Territories",
        houseName = "Yellowknife",
        affectsLine = "Affects people in the Northwest Territories",
        officialSourceName = "ntlegislativeassembly.ca — Legislative Assembly of the Northwest Territories",
        tintHex = 0xFFC27803,
    ),
    NUNAVUT(
        apiCode = "nu",
        label = "Nunavut",
        fullName = "Nunavut",
        placeName = "Nunavut",
        houseName = "Iqaluit",
        affectsLine = "Affects people in Nunavut",
        officialSourceName = "assembly.nu.ca — Legislative Assembly of Nunavut",
        tintHex = 0xFF0891B2,
    );

    val bandTitle: String get() = label.uppercase()

    val isTerritory: Boolean get() = this == NORTHWEST_TERRITORIES || this == NUNAVUT

    fun isVisitor(province: String?, postalCode: String?): Boolean =
        this != FEDERAL && provinceLegislature(province, postalCode) != this

    companion object {
        fun of(billNumber: String?): BillJurisdiction {
            val n = billNumber?.trim().orEmpty()
            return when {
                n.startsWith("NU Bill ", ignoreCase = true) -> NUNAVUT
                n.startsWith("NT Bill ", ignoreCase = true) -> NORTHWEST_TERRITORIES
                n.startsWith("NS Bill ", ignoreCase = true) -> NOVA_SCOTIA
                n.startsWith("NB Bill ", ignoreCase = true) -> NEW_BRUNSWICK
                n.startsWith("QC Bill ", ignoreCase = true) -> QUEBEC
                n.startsWith("NL Bill ", ignoreCase = true) -> NEWFOUNDLAND_AND_LABRADOR
                n.startsWith("SK Bill ", ignoreCase = true) -> SASKATCHEWAN
                n.startsWith("MB Bill ", ignoreCase = true) -> MANITOBA
                n.startsWith("AB Bill ", ignoreCase = true) -> ALBERTA
                n.startsWith("BC Bill ", ignoreCase = true) -> BRITISH_COLUMBIA
                n.startsWith("ON Bill ", ignoreCase = true) -> ONTARIO
                n.startsWith("Bill ", ignoreCase = true) -> ONTARIO
                else -> FEDERAL
            }
        }

        fun billLabel(number: String): String {
            val n = number.trim()
            return if (of(n) == FEDERAL) "Bill $n" else n
        }

        fun provinceLegislature(province: String?, postalCode: String?): BillJurisdiction? {
            val p = province?.trim()?.lowercase().orEmpty()
            when {
                p == "on" || p.contains("ontario") -> return ONTARIO
                p == "bc" || p.contains("british columbia") -> return BRITISH_COLUMBIA
                p == "ab" || p.contains("alberta") -> return ALBERTA
                p == "mb" || p.contains("manitoba") -> return MANITOBA
                p == "sk" || p.contains("saskatchewan") -> return SASKATCHEWAN
                p == "nl" || p.contains("newfoundland") -> return NEWFOUNDLAND_AND_LABRADOR
                p == "qc" || p.contains("quebec") || p.contains("québec") -> return QUEBEC
                p == "nb" || p.contains("new brunswick") -> return NEW_BRUNSWICK
                p == "ns" || p.contains("nova scotia") -> return NOVA_SCOTIA
                p == "nt" || p.contains("northwest territories") -> return NORTHWEST_TERRITORIES
                p == "nu" || p.contains("nunavut") -> return NUNAVUT
            }
            val firstChar = postalCode?.trim()?.uppercase()?.firstOrNull() ?: return null
            return when (firstChar) {
                'K', 'L', 'M', 'N', 'P' -> ONTARIO
                'V' -> BRITISH_COLUMBIA
                'T' -> ALBERTA
                'R' -> MANITOBA
                'S' -> SASKATCHEWAN
                'A' -> NEWFOUNDLAND_AND_LABRADOR
                'G', 'H', 'J' -> QUEBEC
                'E' -> NEW_BRUNSWICK
                'B' -> NOVA_SCOTIA
                // X covers both the Northwest Territories and Nunavut, so it can't pick one.
                else -> null
            }
        }

        fun availableFor(province: String?, postalCode: String?): List<BillJurisdiction> {
            val own = provinceLegislature(province, postalCode)
            return if (own != null) listOf(FEDERAL, own) else listOf(FEDERAL)
        }

        fun menuFor(province: String?, postalCode: String?): List<BillJurisdiction> {
            val home = availableFor(province, postalCode)
            return home + entries.filterNot { it in home }
        }
    }
}
