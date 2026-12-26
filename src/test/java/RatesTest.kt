package app.rates.pocket
import org.junit.Assert.assertEquals
import org.junit.Test
class RatesTest {
    @Test fun conversion() {
        assertEquals("28,000",show(convert("100","USD","PKR"),"PKR"))
        assertEquals("100",show(convert("28000","PKR","USD"),"USD"))
        assertEquals("0.0000001",show(convert("0.01","USD","BTC"),"BTC"))
    }
    @Test fun stock() {
        assertEquals("28,000",show(convert("2","NOVA","PKR"),"PKR"))
        assertEquals("3,500",show(convert("0.25","NOVA","PKR"),"PKR"))
    }
}
