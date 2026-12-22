package com.example.domain.model

enum class BankSector(val label: String) {
    PUBLIC("Public"),
    PRIVATE("Private"),
    PAYMENTS("Payments"),
    SMALL_FINANCE("Small Finance"),
    CUSTOM("Custom")
}

data class IndianBankTemplate(
    val bankKey: String,
    val name: String,
    val shortCode: String,
    val sector: BankSector,
    val primaryColorArgb: Long,
    val secondaryColorArgb: Long,
    val isDefaultEnabled: Boolean = false
)

object IndianBanksCatalog {

    val ALL: List<IndianBankTemplate> = listOf(
        // Default 3 pre-enabled banks (ICICI, Bank of Baroda, SBI)
        IndianBankTemplate("icici", "ICICI Bank", "ICICI", BankSector.PRIVATE, 0xFFF37E20, 0xFF8B1D1D, isDefaultEnabled = true),
        IndianBankTemplate("bob", "Bank of Baroda", "BoB", BankSector.PUBLIC, 0xFFF26522, 0xFF1A3A73, isDefaultEnabled = true),
        IndianBankTemplate("sbi", "State Bank of India", "SBI", BankSector.PUBLIC, 0xFF1E5AA8, 0xFF00B5E2, isDefaultEnabled = true),

        // Public Sector Banks (remaining 10 of 12)
        IndianBankTemplate("pnb", "Punjab National Bank", "PNB", BankSector.PUBLIC, 0xFFA20B3A, 0xFFF4B41A),
        IndianBankTemplate("canara", "Canara Bank", "CNB", BankSector.PUBLIC, 0xFF009CDE, 0xFFFFCB05),
        IndianBankTemplate("ubi", "Union Bank of India", "UBI", BankSector.PUBLIC, 0xFFD71920, 0xFF005DAA),
        IndianBankTemplate("boi", "Bank of India", "BOI", BankSector.PUBLIC, 0xFF005CA9, 0xFFF58220),
        IndianBankTemplate("indian_bank", "Indian Bank", "IB", BankSector.PUBLIC, 0xFF00529B, 0xFF00A859),
        IndianBankTemplate("cbi", "Central Bank of India", "CBI", BankSector.PUBLIC, 0xFF0054A6, 0xFFED1C24),
        IndianBankTemplate("iob", "Indian Overseas Bank", "IOB", BankSector.PUBLIC, 0xFF004C97, 0xFF009ADE),
        IndianBankTemplate("uco", "UCO Bank", "UCO", BankSector.PUBLIC, 0xFF0066B3, 0xFFF7941D),
        IndianBankTemplate("bom", "Bank of Maharashtra", "BoM", BankSector.PUBLIC, 0xFF0072BC, 0xFFFFC20E),
        IndianBankTemplate("psb", "Punjab & Sind Bank", "PSB", BankSector.PUBLIC, 0xFF006837, 0xFFF7B500),

        // Private Sector Banks (remaining 20 of 21)
        IndianBankTemplate("hdfc", "HDFC Bank", "HDFC", BankSector.PRIVATE, 0xFF004C8F, 0xFFED232A),
        IndianBankTemplate("axis", "Axis Bank", "AXIS", BankSector.PRIVATE, 0xFF97144D, 0xFF5D0D30),
        IndianBankTemplate("kotak", "Kotak Mahindra Bank", "KMB", BankSector.PRIVATE, 0xFFED1C24, 0xFF003874),
        IndianBankTemplate("indusind", "IndusInd Bank", "IIB", BankSector.PRIVATE, 0xFF8C1D40, 0xFFC59B27),
        IndianBankTemplate("yes", "YES Bank", "YES", BankSector.PRIVATE, 0xFF005197, 0xFFED1C24),
        IndianBankTemplate("idfc", "IDFC FIRST Bank", "IDFC", BankSector.PRIVATE, 0xFF9D1D27, 0xFF5B1218),
        IndianBankTemplate("federal", "Federal Bank", "FED", BankSector.PRIVATE, 0xFF004C97, 0xFFFDB913),
        IndianBankTemplate("rbl", "RBL Bank", "RBL", BankSector.PRIVATE, 0xFF0F2D6B, 0xFFD9261C),
        IndianBankTemplate("bandhan", "Bandhan Bank", "BDBL", BankSector.PRIVATE, 0xFF004687, 0xFFEF7D00),
        IndianBankTemplate("idbi", "IDBI Bank", "IDBI", BankSector.PRIVATE, 0xFF00836C, 0xFFF37021),
        IndianBankTemplate("sib", "South Indian Bank", "SIB", BankSector.PRIVATE, 0xFFC4161C, 0xFF1F4E79),
        IndianBankTemplate("kvb", "Karur Vysya Bank", "KVB", BankSector.PRIVATE, 0xFF008B45, 0xFFD4AF37),
        IndianBankTemplate("kbl", "Karnataka Bank", "KBL", BankSector.PRIVATE, 0xFF6B2D8B, 0xFFE31837),
        IndianBankTemplate("cub", "City Union Bank", "CUB", BankSector.PRIVATE, 0xFF004D9F, 0xFFF37021),
        IndianBankTemplate("csb", "CSB Bank", "CSB", BankSector.PRIVATE, 0xFF003366, 0xFFE31E24),
        IndianBankTemplate("dcb", "DCB Bank", "DCB", BankSector.PRIVATE, 0xFF005A8B, 0xFFEF7D00),
        IndianBankTemplate("dhanlaxmi", "Dhanlaxmi Bank", "DLB", BankSector.PRIVATE, 0xFF7B1F2A, 0xFFD4A017),
        IndianBankTemplate("jk", "Jammu & Kashmir Bank", "JKB", BankSector.PRIVATE, 0xFF0072B5, 0xFF009B4D),
        IndianBankTemplate("nainital", "Nainital Bank", "NTB", BankSector.PRIVATE, 0xFF0054A6, 0xFFED1C24),
        IndianBankTemplate("tmb", "Tamilnad Mercantile Bank", "TMB", BankSector.PRIVATE, 0xFF8B1A5D, 0xFFF5A623),

        // Payments Banks (5)
        IndianBankTemplate("airtel_pb", "Airtel Payments Bank", "AIR", BankSector.PAYMENTS, 0xFFED1C24, 0xFF8A0000),
        IndianBankTemplate("ippb", "India Post Payments Bank", "IPPB", BankSector.PAYMENTS, 0xFFD32F2F, 0xFFFFC107),
        IndianBankTemplate("fino", "FINO Payments Bank", "FINO", BankSector.PAYMENTS, 0xFF1D4F91, 0xFFEF6C00),
        IndianBankTemplate("jio_pb", "Jio Payments Bank", "JIO", BankSector.PAYMENTS, 0xFF0A2885, 0xFF0078AD),
        IndianBankTemplate("nsdl_pb", "NSDL Payments Bank", "NSDL", BankSector.PAYMENTS, 0xFF1B365D, 0xFFEF6C00),

        // Small Finance Banks (11)
        IndianBankTemplate("au_sfb", "AU Small Finance Bank", "AU", BankSector.SMALL_FINANCE, 0xFF5C2D91, 0xFFF37021),
        IndianBankTemplate("equitas", "Equitas Small Finance Bank", "EQ", BankSector.SMALL_FINANCE, 0xFF003B71, 0xFF00A859),
        IndianBankTemplate("ujjivan", "Ujjivan Small Finance Bank", "UJV", BankSector.SMALL_FINANCE, 0xFF00857C, 0xFFFFC72C),
        IndianBankTemplate("jana", "Jana Small Finance Bank", "JANA", BankSector.SMALL_FINANCE, 0xFF6A1B9A, 0xFFF57C00),
        IndianBankTemplate("suryoday", "Suryoday Small Finance Bank", "SSFB", BankSector.SMALL_FINANCE, 0xFFF37021, 0xFF004C97),
        IndianBankTemplate("esaf", "ESAF Small Finance Bank", "ESAF", BankSector.SMALL_FINANCE, 0xFFEF6C00, 0xFF2E7D32),
        IndianBankTemplate("utkarsh", "Utkarsh Small Finance Bank", "UTK", BankSector.SMALL_FINANCE, 0xFF1A237E, 0xFFF57C00),
        IndianBankTemplate("capital_sfb", "Capital Small Finance Bank", "CAP", BankSector.SMALL_FINANCE, 0xFF005B96, 0xFFF7941D),
        IndianBankTemplate("shivalik", "Shivalik Small Finance Bank", "SHV", BankSector.SMALL_FINANCE, 0xFF00695C, 0xFF0288D1),
        IndianBankTemplate("unity", "Unity Small Finance Bank", "UNI", BankSector.SMALL_FINANCE, 0xFFC62828, 0xFF1565C0),
        IndianBankTemplate("slice_sfb", "Slice / North East SFB", "SLC", BankSector.SMALL_FINANCE, 0xFF6200EA, 0xFFFF6D00)
    )

    val DEFAULT_KEYS: Set<String> = ALL.filter { it.isDefaultEnabled }.map { it.bankKey }.toSet()

    fun findByKey(key: String): IndianBankTemplate? = ALL.firstOrNull { it.bankKey == key }
}

object BankColorSwatches {
    val PALETTE: List<Pair<Long, Long>> = listOf(
        0xFF1E5AA8L to 0xFF00B5E2L, // SBI Blue
        0xFFF37E20L to 0xFF8B1D1DL, // ICICI Orange/Maroon
        0xFF004C8FL to 0xFFED232AL, // HDFC Blue/Red
        0xFF97144DL to 0xFF5D0D30L, // Axis Burgundy
        0xFF00836CL to 0xFFF37021L, // Teal/Orange
        0xFF5C2D91L to 0xFFF37021L, // Royal Purple
        0xFF006837L to 0xFFF7B500L, // Emerald/Gold
        0xFF37474FL to 0xFF78909CL  // Executive Slate
    )
}

object PaymentMethodIconKeys {
    val PRESETS: List<Pair<String, String>> = listOf(
        "upi" to "UPI / QR",
        "cash" to "Cash",
        "bank" to "Bank",
        "card" to "Card",
        "wallet" to "Wallet",
        "cheque" to "Cheque",
        "contactless" to "Tap / NFC"
    )
}

object BankIconKeys {
    val PRESETS: List<Pair<String, String>> = listOf(
        "monogram" to "Monogram",
        "account_balance" to "Bank",
        "savings" to "Savings",
        "shield" to "Secure",
        "payments" to "Pay",
        "star" to "Star"
    )
}
