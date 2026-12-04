package dev.v0idnetwork.netscope.domain

object SubnetCalculator {
    data class Result(val network: String, val broadcast: String, val mask: String, val firstHost: String, val lastHost: String,
                      val hostCount: Long, val firstL: Long, val lastL: Long)

    fun toLong(b: ByteArray) = b.fold(0L) { a, x -> (a shl 8) or (x.toLong() and 0xff) }
    fun fmt(v: Long) = (3 downTo 0).joinToString(".") { ((v shr (it * 8)) and 0xff).toString() }

    fun calculate(ip: ByteArray, prefix: Int): Result {
        require(ip.size == 4 && prefix in 0..32)
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val net = toLong(ip) and mask
        val bc = (net or mask.inv()) and 0xFFFFFFFFL
        val total = 1L shl (32 - prefix)
        val p2p = prefix >= 31
        val first = if (p2p) net else net + 1
        val last = if (p2p) bc else bc - 1
        return Result(fmt(net), fmt(bc), fmt(mask), fmt(first), fmt(last), if (p2p) total else total - 2, first, last)
    }
}
