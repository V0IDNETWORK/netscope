package dev.v0idnetwork.netscope
import dev.v0idnetwork.netscope.domain.SubnetCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class SubnetCalculatorTest {
    private fun ip(a: Int, b: Int, c: Int, d: Int) = byteArrayOf(a.toByte(), b.toByte(), c.toByte(), d.toByte())
    @Test fun slash24() {
        val r = SubnetCalculator.calculate(ip(192, 168, 1, 10), 24)
        assertEquals("192.168.1.0", r.network); assertEquals("192.168.1.255", r.broadcast)
        assertEquals("255.255.255.0", r.mask); assertEquals(254L, r.hostCount)
        assertEquals("192.168.1.1", r.firstHost); assertEquals("192.168.1.254", r.lastHost)
    }
    @Test fun slash30() { assertEquals(2L, SubnetCalculator.calculate(ip(10, 0, 0, 5), 30).hostCount) }
    @Test fun highOctetDoesNotGoNegative() { assertEquals("200.1.2.0", SubnetCalculator.calculate(ip(200, 1, 2, 3), 24).network) }
}
