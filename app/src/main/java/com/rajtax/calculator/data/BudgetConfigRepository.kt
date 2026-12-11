package com.rajtax.calculator.data

import android.content.Context
import com.rajtax.calculator.model.BudgetConfig
import com.rajtax.calculator.model.PaySlabRule
import com.rajtax.calculator.model.TaxSlabRule
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

class BudgetConfigRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): BudgetConfig {
        val raw = prefs.getString(KEY_CONFIG_JSON, null) ?: return BudgetConfig.default()
        return runCatching { fromJson(raw) }.getOrElse { BudgetConfig.default() }
    }

    fun saveConfig(config: BudgetConfig) {
        prefs.edit().putString(KEY_CONFIG_JSON, toJson(config)).apply()
    }

    fun resetConfig(): BudgetConfig {
        val defaults = BudgetConfig.default()
        saveConfig(defaults)
        return defaults
    }

    fun verifyPassword(candidate: String): Boolean {
        val savedHash = prefs.getString(KEY_PASSWORD_HASH, null)
        val candidateHash = sha256(candidate)
        return if (savedHash == null) {
            candidate == DEFAULT_CONTROLLER_PASSWORD
        } else {
            savedHash == candidateHash
        }
    }

    fun updatePassword(newPassword: String) {
        prefs.edit().putString(KEY_PASSWORD_HASH, sha256(newPassword)).apply()
    }

    fun isDefaultPasswordActive(): Boolean = prefs.getString(KEY_PASSWORD_HASH, null) == null

    companion object {
        private const val PREFS_NAME = "raj_tax_master_controller"
        private const val KEY_CONFIG_JSON = "budget_config_json"
        private const val KEY_PASSWORD_HASH = "controller_password_hash"
        const val DEFAULT_CONTROLLER_PASSWORD = "2026"

        private fun sha256(value: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest(value.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }

        fun toJson(c: BudgetConfig): String {
            val root = JSONObject()
            root.put("startYear", c.startYear)
            root.put("daMarApr", c.daMarApr)
            root.put("daMayOct", c.daMayOct)
            root.put("daNovFeb", c.daNovFeb)
            root.put("incrementPercent", c.incrementPercent)
            root.put("incrementRoundStep", c.incrementRoundStep)
            root.put("bonusAmount", c.bonusAmount)
            root.put("bonusGpfPercent", c.bonusGpfPercent)
            root.put("hitkariStateServiceAmount", c.hitkariStateServiceAmount)
            root.put("hitkariOtherCadreAmount", c.hitkariOtherCadreAmount)
            root.put("hitkariMonth", c.hitkariMonth)
            root.put("gisMonth", c.gisMonth)
            root.put("defaultHraRate", c.defaultHraRate)
            root.put("hraOptions", JSONArray(c.hraOptions))
            root.put("gisOptions", JSONArray(c.gisOptions))
            root.put("ccaOptions", JSONArray(c.ccaOptions))
            root.put("stdDeductionDefault", c.stdDeductionDefault)
            root.put("stdDeductionOptions", JSONArray(c.stdDeductionOptions))
            root.put("sec10_14TransportMax", c.sec10_14TransportMax)
            root.put("npsMaxPercent", c.npsMaxPercent)
            root.put("familyPensionMaxLimit", c.familyPensionMaxLimit)
            root.put("rebate87aMaxIncome", c.rebate87aMaxIncome)
            root.put("rebate87aMarginalCap", c.rebate87aMarginalCap)
            root.put("cessPercent", c.cessPercent)

            root.put("taxSlabs", JSONArray().apply {
                c.taxSlabs.forEach { s ->
                    put(JSONObject().apply {
                        put("upperLimit", s.upperLimit ?: JSONObject.NULL)
                        put("ratePercent", s.ratePercent)
                    })
                }
            })
            root.put("gpfSlabs", JSONArray().apply {
                c.gpfSlabs.forEach { s ->
                    put(JSONObject().apply {
                        put("upToBasic", s.upToBasic ?: JSONObject.NULL)
                        put("amount", s.amount)
                    })
                }
            })
            root.put("rghsSlabs", JSONArray().apply {
                c.rghsSlabs.forEach { s ->
                    put(JSONObject().apply {
                        put("upToBasic", s.upToBasic ?: JSONObject.NULL)
                        put("amount", s.amount)
                    })
                }
            })
            return root.toString(2)
        }

        fun fromJson(json: String): BudgetConfig {
            val root = JSONObject(json)
            val d = BudgetConfig.default()

            fun parseLongList(key: String, fallback: List<Long>): List<Long> {
                val arr = root.optJSONArray(key) ?: return fallback
                val res = (0 until arr.length()).mapNotNull { arr.optString(it).trim().toLongOrNull() }
                return res.ifEmpty { fallback }
            }

            fun parseStringList(key: String, fallback: List<String>): List<String> {
                val arr = root.optJSONArray(key) ?: return fallback
                val res = (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }
                return res.ifEmpty { fallback }
            }

            val taxSlabsArr = root.optJSONArray("taxSlabs")
            val taxSlabs = if (taxSlabsArr != null && taxSlabsArr.length() > 0) {
                (0 until taxSlabsArr.length()).map { idx ->
                    val o = taxSlabsArr.getJSONObject(idx)
                    TaxSlabRule(
                        upperLimit = if (o.isNull("upperLimit")) null else o.getLong("upperLimit"),
                        ratePercent = o.optInt("ratePercent", 0)
                    )
                }
            } else d.taxSlabs

            fun parsePaySlabs(key: String, fallback: List<PaySlabRule>): List<PaySlabRule> {
                val arr = root.optJSONArray(key) ?: return fallback
                if (arr.length() == 0) return fallback
                return (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    PaySlabRule(
                        upToBasic = if (o.isNull("upToBasic")) null else o.getLong("upToBasic"),
                        amount = o.optLong("amount", 0L)
                    )
                }
            }

            return BudgetConfig(
                startYear = root.optInt("startYear", d.startYear),
                daMarApr = root.optInt("daMarApr", d.daMarApr),
                daMayOct = root.optInt("daMayOct", d.daMayOct),
                daNovFeb = root.optInt("daNovFeb", d.daNovFeb),
                incrementPercent = root.optDouble("incrementPercent", d.incrementPercent),
                incrementRoundStep = root.optLong("incrementRoundStep", d.incrementRoundStep),
                bonusAmount = root.optLong("bonusAmount", d.bonusAmount),
                bonusGpfPercent = root.optInt("bonusGpfPercent", d.bonusGpfPercent),
                hitkariStateServiceAmount = root.optLong("hitkariStateServiceAmount", d.hitkariStateServiceAmount),
                hitkariOtherCadreAmount = root.optLong("hitkariOtherCadreAmount", d.hitkariOtherCadreAmount),
                hitkariMonth = root.optInt("hitkariMonth", d.hitkariMonth),
                gisMonth = root.optInt("gisMonth", d.gisMonth),
                defaultHraRate = root.optString("defaultHraRate", d.defaultHraRate).ifBlank { d.defaultHraRate },
                hraOptions = parseStringList("hraOptions", d.hraOptions),
                gisOptions = parseLongList("gisOptions", d.gisOptions),
                ccaOptions = parseStringList("ccaOptions", d.ccaOptions),
                stdDeductionDefault = root.optLong("stdDeductionDefault", d.stdDeductionDefault),
                stdDeductionOptions = parseLongList("stdDeductionOptions", d.stdDeductionOptions),
                sec10_14TransportMax = root.optLong("sec10_14TransportMax", d.sec10_14TransportMax),
                npsMaxPercent = root.optInt("npsMaxPercent", d.npsMaxPercent),
                familyPensionMaxLimit = root.optLong("familyPensionMaxLimit", d.familyPensionMaxLimit),
                rebate87aMaxIncome = root.optLong("rebate87aMaxIncome", d.rebate87aMaxIncome),
                rebate87aMarginalCap = root.optLong("rebate87aMarginalCap", d.rebate87aMarginalCap),
                cessPercent = root.optInt("cessPercent", d.cessPercent),
                taxSlabs = taxSlabs,
                gpfSlabs = parsePaySlabs("gpfSlabs", d.gpfSlabs),
                rghsSlabs = parsePaySlabs("rghsSlabs", d.rghsSlabs)
            )
        }
    }
}
