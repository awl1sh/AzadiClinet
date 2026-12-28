package ir.co.azadi.clinet.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.telephony.TelephonyManager
import java.util.Locale

/**
 * Best-effort operator/network classifier.
 *
 * It never requests phone/SIM permissions and never reads phone numbers, IMSI,
 * ICCID, or subscriber identifiers. Android may hide carrier identifiers on
 * some devices; callers must treat UNKNOWN as a normal result and allow manual
 * selection rather than guessing.
 */
object OperatorDetector {
    enum class Access { MOBILE, WIFI, ETHERNET, OTHER, OFFLINE, UNKNOWN }

    enum class Operator(val labelFa: String, val key: String) {
        MCI("همراه اول", "mci"),
        IRANCELL("ایرانسل", "mtn_irancell"),
        RIGHTEL("رایتل", "rightel"),
        SHATEL("شاتل موبایل", "shatel_mobile"),
        UNKNOWN("اپراتور نامشخص", "unknown")
    }

    data class NetworkProfile(
        val access: Access,
        val operator: Operator,
        val operatorName: String?,
        val countryIso: String?,
        val mccMnc: String?,
        val confidence: Int,
        val detectedAtMillis: Long = System.currentTimeMillis()
    )

    fun detect(context: Context): NetworkProfile {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = runCatching { connectivity?.activeNetwork }.getOrNull()
        val capabilities = runCatching { connectivity?.getNetworkCapabilities(network) }.getOrNull()

        val access = when {
            capabilities == null -> Access.OFFLINE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Access.MOBILE
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Access.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Access.ETHERNET
            else -> Access.OTHER
        }

        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val operatorName = runCatching { telephony?.networkOperatorName?.trim()?.takeIf(String::isNotEmpty) }.getOrNull()
        val networkOperator = runCatching { telephony?.networkOperator?.trim()?.takeIf { it.length >= 5 } }.getOrNull()
        val simOperator = runCatching { telephony?.simOperator?.trim()?.takeIf { it.length >= 5 } }.getOrNull()
        val mccMnc = networkOperator ?: simOperator
        val countryIso = runCatching { telephony?.networkCountryIso?.lowercase(Locale.ROOT)?.takeIf(String::isNotBlank) }.getOrNull()

        val operator = classify(mccMnc, operatorName)
        val confidence = when {
            mccMnc != null && operator != Operator.UNKNOWN -> 95
            operatorName != null && operator != Operator.UNKNOWN -> 70
            else -> 0
        }

        return NetworkProfile(
            access = access,
            operator = operator,
            operatorName = operatorName,
            countryIso = countryIso,
            mccMnc = mccMnc,
            confidence = confidence
        )
    }

    private fun classify(mccMnc: String?, name: String?): Operator {
        val normalizedName = name.orEmpty().lowercase(Locale.ROOT)
        if (mccMnc != null && mccMnc.startsWith("432")) {
            val mnc = mccMnc.drop(3)
            when {
                mnc in setOf("11", "12", "13", "14", "19", "20", "21", "32") -> return Operator.MCI
                mnc in setOf("35", "40", "50", "70", "71", "93") -> return Operator.IRANCELL
                mnc in setOf("20", "21") -> return Operator.RIGHTEL
                mnc in setOf("08", "09") -> return Operator.SHATEL
            }
        }
        return when {
            "mci" in normalizedName || "hamrah" in normalizedName || "همراه اول" in normalizedName -> Operator.MCI
            "irancell" in normalizedName || "mtn" in normalizedName || "ایرانسل" in normalizedName -> Operator.IRANCELL
            "rightel" in normalizedName || "رایتل" in normalizedName -> Operator.RIGHTEL
            "shatel" in normalizedName || "شاتل" in normalizedName -> Operator.SHATEL
            else -> Operator.UNKNOWN
        }
    }
}
