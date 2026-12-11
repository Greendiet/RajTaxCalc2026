package com.rajtax.calculator.model

data class TaxSlabRule(
    val upperLimit: Long?, // null means "and above"
    val ratePercent: Int
)

data class PaySlabRule(
    val upToBasic: Long?, // inclusive upper bound of Basic Pay; null means "and above"
    val amount: Long
)

data class BudgetConfig(
    val startYear: Int = 2026,
    val daMarApr: Int = 58,
    val daMayOct: Int = 60,
    val daNovFeb: Int = 63,
    val incrementPercent: Double = 3.0,
    val incrementRoundStep: Long = 100L,
    val bonusAmount: Long = 6_774L,
    val bonusGpfPercent: Int = 25,
    val hitkariStateServiceAmount: Long = 500L,
    val hitkariOtherCadreAmount: Long = 250L,
    val hitkariMonth: Int = 12,
    val gisMonth: Int = 4,
    val defaultHraRate: String = "10%",
    val hraOptions: List<String> = listOf("NA", "10%", "20%", "30%"),
    val gisOptions: List<Long> = listOf(0L, 700L, 1400L, 2100L),
    val ccaOptions: List<String> = listOf("NA", "320", "620", "1000", "1240"),
    val stdDeductionDefault: Long = 75_000L,
    val stdDeductionOptions: List<Long> = listOf(0L, 50_000L, 75_000L),
    val sec10_14TransportMax: Long = 19_200L,
    val npsMaxPercent: Int = 14,
    val familyPensionMaxLimit: Long = 25_000L,
    val rebate87aMaxIncome: Long = 1_200_000L,
    val rebate87aMarginalCap: Long = 1_270_584L, // <= 0L uses dynamic marginal relief
    val cessPercent: Int = 4,
    val taxSlabs: List<TaxSlabRule> = DEFAULT_TAX_SLABS,
    val gpfSlabs: List<PaySlabRule> = DEFAULT_GPF_SLABS,
    val rghsSlabs: List<PaySlabRule> = DEFAULT_RGHS_SLABS
) {
    val endYear: Int get() = startYear + 1
    val yyStart: String get() = (startYear % 100).toString().padStart(2, '0')
    val yyEnd: String get() = (endYear % 100).toString().padStart(2, '0')
    val fyLabel: String get() = "$startYear-$yyEnd"
    val fyFileSuffix: String get() = "${startYear}_$yyEnd"
    val prevFyLabel: String get() = "${startYear - 1}-$yyStart"

    fun monthDefs(): List<Pair<Int, String>> = listOf(
        3 to "Mar/$startYear",
        4 to "Apr/$startYear",
        5 to "May/$startYear",
        6 to "Jun/$startYear",
        7 to "Jul/$startYear",
        8 to "Aug/$startYear",
        9 to "Sep/$startYear",
        10 to "Oct/$startYear",
        11 to "Nov/$startYear",
        12 to "Dec/$startYear",
        1 to "Jan/$endYear",
        2 to "Feb/$endYear"
    )

    fun daArrear1To4Label(): String = "DA Arrear\n1/$yyStart to 4/$yyStart"
    fun daArrear7To10Label(): String = "DA Arrear\n7/$yyStart to 10/$yyStart"
    fun surrenderLabel(): String = "Surrender\n$fyLabel"
    fun bonusLabel(): String = "Bonus\n$prevFyLabel"

    fun normalizedTaxSlabs(): List<TaxSlabRule> {
        val src = taxSlabs.ifEmpty { DEFAULT_TAX_SLABS }
        return if (src.size >= 7) src.take(7) else {
            src + List(7 - src.size) { TaxSlabRule(upperLimit = null, ratePercent = src.last().ratePercent) }
        }
    }

    fun slabDescriptions(formatter: (Long) -> String): List<Pair<String, String>> {
        val slabs = normalizedTaxSlabs()
        var prevUpper = 0L
        return slabs.mapIndexed { idx, s ->
            val rateTxt = if (s.ratePercent == 0) "Nil" else "${s.ratePercent}%"
            val desc = when {
                idx == 0 && s.upperLimit != null -> "रूपये ${formatter(s.upperLimit)} तक"
                s.upperLimit == null || idx == slabs.lastIndex -> "रूपये ${formatter(prevUpper + 1L)} से अधिक"
                else -> "रूपये ${formatter(prevUpper + 1L)} से रूपये ${formatter(s.upperLimit)} तक"
            }
            if (s.upperLimit != null) prevUpper = s.upperLimit
            desc to rateTxt
        }
    }

    companion object {
        val DEFAULT_TAX_SLABS = listOf(
            TaxSlabRule(400_000L, 0),
            TaxSlabRule(800_000L, 5),
            TaxSlabRule(1_200_000L, 10),
            TaxSlabRule(1_600_000L, 15),
            TaxSlabRule(2_000_000L, 20),
            TaxSlabRule(2_400_000L, 25),
            TaxSlabRule(null, 30)
        )

        val DEFAULT_GPF_SLABS = listOf(
            PaySlabRule(23_100L, 1450L),
            PaySlabRule(28_500L, 1625L),
            PaySlabRule(38_500L, 2100L),
            PaySlabRule(51_500L, 2850L),
            PaySlabRule(62_000L, 3575L),
            PaySlabRule(72_000L, 4200L),
            PaySlabRule(80_000L, 4800L),
            PaySlabRule(116_000L, 6150L),
            PaySlabRule(167_000L, 8900L),
            PaySlabRule(null, 10500L)
        )

        val DEFAULT_RGHS_SLABS = listOf(
            PaySlabRule(18_000L, 265L),
            PaySlabRule(33_500L, 440L),
            PaySlabRule(54_000L, 658L),
            PaySlabRule(null, 875L)
        )

        fun default(): BudgetConfig = BudgetConfig()
    }
}
