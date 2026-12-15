package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Units supported by Mini-Tool 1: Bullion Weight Converter.
 */
enum class BullionWeightUnit(
    val gramsFactor: BigDecimal
) {
    GRAM(BigDecimal("1")),
    TOLA(BigDecimal("11.6638")),
    BHARI(BigDecimal("11.6638")),
    TROY_OUNCE(BigDecimal("31.1035"))
}

/**
 * Gold karats supported by Mini-Tool 2 & 3.
 */
enum class GoldKaratOption(
    val code: String,
    val fineness: Int
) {
    K24("24K", 999),
    K22("22K", 916),
    K18("18K", 750),
    K14("14K", 585)
}

/**
 * Metal purity options for Mini-Tool 4: Live Unit Rate Scale.
 */
enum class RateScaleMetal(
    val metalType: MetalType,
    val purityCode: String
) {
    GOLD_24K(MetalType.GOLD, "24K"),
    GOLD_22K(MetalType.GOLD, "22K"),
    SILVER_999(MetalType.SILVER, "999")
}

@Immutable
data class BullionWeightConversionResult(
    val grams: BigDecimal,
    val tolas: BigDecimal,
    val bharis: BigDecimal,
    val troyOunces: BigDecimal
)

@Immutable
data class PurityKaratConversionResult(
    val pure24kGrams: BigDecimal,
    val equivalent916Grams: BigDecimal,
    val liveRatePerGram: BigDecimal,
    val spotMeltValue: BigDecimal
)

@Immutable
data class OldGoldEstimateResult(
    val netPayableGrams: BigDecimal,
    val liveRatePerGram: BigDecimal,
    val deductionPercent: BigDecimal,
    val estimatedExchangeValue: BigDecimal
)

enum class RateScaleUnitKind {
    ONE_GRAM,
    EIGHT_GRAMS_PAVAN,
    TEN_GRAMS,
    ONE_TOLA,
    HUNDRED_GRAMS,
    ONE_KG
}

@Immutable
data class RateScaleEntry(
    val kind: RateScaleUnitKind,
    val gramsMultiplier: BigDecimal,
    val price: BigDecimal
)

/**
 * Pure BigDecimal bullion conversion & estimation helpers for the Tools screen.
 */
object BullionToolsEngine {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val MONEY_ZERO = BigDecimal("0.00")
    private val GRAMS_ZERO = BigDecimal("0.0000")

    val TOLA_GRAMS = BigDecimal("11.6638")
    val TOLA_RATE_SCALE_GRAMS = BigDecimal("11.664")
    val TROY_OZ_GRAMS = BigDecimal("31.1035")

    fun convertWeight(value: BigDecimal, sourceUnit: BullionWeightUnit): BullionWeightConversionResult {
        val safeValue = if (value > BigDecimal.ZERO) value else BigDecimal.ZERO
        val grams = safeValue.multiply(sourceUnit.gramsFactor, MC)
        return BullionWeightConversionResult(
            grams = grams.setScale(4, RoundingMode.HALF_UP),
            tolas = grams.divide(TOLA_GRAMS, 6, RoundingMode.HALF_UP),
            bharis = grams.divide(TOLA_GRAMS, 6, RoundingMode.HALF_UP),
            troyOunces = grams.divide(TROY_OZ_GRAMS, 6, RoundingMode.HALF_UP)
        )
    }

    fun convertWeight(value: Double, sourceUnit: BullionWeightUnit): BullionWeightConversionResult {
        val bd = if (value.isFinite() && value > 0.0) BigDecimal.valueOf(value) else BigDecimal.ZERO
        return convertWeight(bd, sourceUnit)
    }

    fun convertPurityValue(
        netWeightGrams: BigDecimal,
        sourcePurity: GoldKaratOption,
        gold24kPerGram: BigDecimal
    ): PurityKaratConversionResult {
        val safeWeight = if (netWeightGrams > BigDecimal.ZERO) netWeightGrams else BigDecimal.ZERO
        val pure24k = safeWeight.multiply(BigDecimal.valueOf(sourcePurity.fineness.toLong()), MC)
            .divide(BigDecimal("999"), 6, RoundingMode.HALF_UP)
        val eq916 = pure24k.multiply(BigDecimal("999"), MC)
            .divide(BigDecimal("916"), 6, RoundingMode.HALF_UP)
        val liveRate = MetalCalculator.computePurityRate(
            metal = MetalType.GOLD,
            purityCode = sourcePurity.code,
            baseRate24kOr999 = gold24kPerGram
        )
        return PurityKaratConversionResult(
            pure24kGrams = pure24k,
            equivalent916Grams = eq916,
            liveRatePerGram = liveRate,
            spotMeltValue = safeWeight.multiply(liveRate, MC).setScale(2, RoundingMode.HALF_UP)
        )
    }

    fun convertPurityValue(
        netWeightGrams: Double,
        sourcePurity: GoldKaratOption,
        gold24kPerGram: Double
    ): PurityKaratConversionResult = convertPurityValue(
        netWeightGrams = if (netWeightGrams.isFinite() && netWeightGrams > 0.0) BigDecimal.valueOf(netWeightGrams) else GRAMS_ZERO,
        sourcePurity = sourcePurity,
        gold24kPerGram = if (gold24kPerGram.isFinite() && gold24kPerGram > 0.0) BigDecimal.valueOf(gold24kPerGram) else MONEY_ZERO
    )

    fun estimateOldGoldExchange(
        weightGrams: BigDecimal,
        purity: GoldKaratOption,
        deductionPercent: BigDecimal,
        gold24kPerGram: BigDecimal
    ): OldGoldEstimateResult {
        val safeWeight = if (weightGrams > BigDecimal.ZERO) weightGrams else BigDecimal.ZERO
        val safeDeduction = deductionPercent.max(BigDecimal.ZERO).min(HUNDRED)
        val factor = BigDecimal.ONE.subtract(safeDeduction.divide(HUNDRED, MC), MC).max(BigDecimal.ZERO)
        val liveRate = MetalCalculator.computePurityRate(
            metal = MetalType.GOLD,
            purityCode = purity.code,
            baseRate24kOr999 = gold24kPerGram
        )
        val netGrams = safeWeight.multiply(factor, MC).setScale(4, RoundingMode.HALF_UP)
        val exchangeVal = safeWeight.multiply(liveRate, MC).multiply(factor, MC).setScale(2, RoundingMode.HALF_UP)
        return OldGoldEstimateResult(
            netPayableGrams = netGrams,
            liveRatePerGram = liveRate,
            deductionPercent = safeDeduction,
            estimatedExchangeValue = exchangeVal
        )
    }

    fun estimateOldGoldExchange(
        weightGrams: Double,
        purity: GoldKaratOption,
        deductionPercent: Double,
        gold24kPerGram: Double
    ): OldGoldEstimateResult = estimateOldGoldExchange(
        weightGrams = if (weightGrams.isFinite() && weightGrams > 0.0) BigDecimal.valueOf(weightGrams) else BigDecimal.ZERO,
        purity = purity,
        deductionPercent = if (deductionPercent.isFinite()) BigDecimal.valueOf(deductionPercent) else BigDecimal.ZERO,
        gold24kPerGram = if (gold24kPerGram.isFinite() && gold24kPerGram > 0.0) BigDecimal.valueOf(gold24kPerGram) else MONEY_ZERO
    )

    fun buildRateScale(
        metal: RateScaleMetal,
        gold24kPerGram: BigDecimal,
        silver999PerGram: BigDecimal
    ): List<RateScaleEntry> {
        val baseSpot = when (metal.metalType) {
            MetalType.GOLD -> gold24kPerGram
            MetalType.SILVER -> silver999PerGram
        }
        val perGram = MetalCalculator.computePurityRate(
            metal = metal.metalType,
            purityCode = metal.purityCode,
            baseRate24kOr999 = baseSpot
        )

        val lastEntry = if (metal.metalType == MetalType.SILVER) {
            RateScaleUnitKind.ONE_KG to BigDecimal("1000")
        } else {
            RateScaleUnitKind.HUNDRED_GRAMS to BigDecimal("100")
        }

        val specs = listOf(
            RateScaleUnitKind.ONE_GRAM to BigDecimal("1"),
            RateScaleUnitKind.EIGHT_GRAMS_PAVAN to BigDecimal("8"),
            RateScaleUnitKind.TEN_GRAMS to BigDecimal("10"),
            RateScaleUnitKind.ONE_TOLA to TOLA_RATE_SCALE_GRAMS,
            lastEntry
        )

        return specs.map { (kind, multiplier) ->
            RateScaleEntry(
                kind = kind,
                gramsMultiplier = multiplier,
                price = perGram.multiply(multiplier, MC).setScale(2, RoundingMode.HALF_UP)
            )
        }
    }

    fun buildRateScale(
        metal: RateScaleMetal,
        gold24kPerGram: Double,
        silver999PerGram: Double
    ): List<RateScaleEntry> = buildRateScale(
        metal = metal,
        gold24kPerGram = if (gold24kPerGram.isFinite()) BigDecimal.valueOf(gold24kPerGram) else BigDecimal.ZERO,
        silver999PerGram = if (silver999PerGram.isFinite()) BigDecimal.valueOf(silver999PerGram) else BigDecimal.ZERO
    )
}
