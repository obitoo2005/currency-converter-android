package app.rates.pocket

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class Asset(val code:String, val name:String, val units:String, val change:String, val symbol:String="")
val cash = listOf(
    Asset("USD","US Dollar","1","+0.00","$"),
    Asset("PKR","Pakistani Rupee","280","+0.34","₨"),
    Asset("EUR","Euro","0.92","−0.12","€"),
    Asset("GBP","British Pound","0.78","+0.18","£"),
    Asset("AED","UAE Dirham","3.67","+0.01","د.إ"),
    Asset("SAR","Saudi Riyal","3.75","−0.02","ر.س"),
    Asset("INR","Indian Rupee","84","+0.22","₹"),
    Asset("JPY","Japanese Yen","151","−0.45","¥"),
    Asset("CAD","Canadian Dollar","1.38","+0.15","C$"),
    Asset("AUD","Australian Dollar","1.52","−0.39","A$"),
    Asset("CNY","Chinese Yuan","7.21","+0.11","¥"),
    Asset("BDT","Bangladeshi Taka","120","−0.05","৳")
)
val crypto = listOf(
    Asset("BTC","Bitcoin","0.00001","+2.48","₿"),
    Asset("ETH","Ethereum","0.0004","−1.23","Ξ"),
    Asset("SOL","Solana","0.00625","+3.04"),
    Asset("USDT","Tether","1","+0.01")
)
val stocks = listOf(
    Asset("NOVA","Nova Labs","50","+1.25","NASDAQ"),
    Asset("ELM","Elm Energy","84.25","−0.62","NYSE"),
    Asset("ARC","Arc Systems","132","+2.41","NASDAQ")
)
val assets = (cash + crypto + stocks).associateBy { it.code }
fun convert(value:String, from:String, to:String):BigDecimal {
    val quantity = value.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val start = assets.getValue(from)
    val price = start.units.toBigDecimal()
    val numerator = quantity * assets.getValue(to).units.toBigDecimal()
    return if (start in stocks) numerator * price else numerator.divide(price, MathContext.DECIMAL128)
}
fun show(n:BigDecimal, code:String):String {
    val scale = maxOf(if(assets[code] in crypto) 12 else 2, n.scale()-n.precision()+3)
    return DecimalFormat("#,##0",DecimalFormatSymbols(Locale.US)).apply {
        maximumFractionDigits = scale
        roundingMode = RoundingMode.HALF_UP
    }.format(n)
}
