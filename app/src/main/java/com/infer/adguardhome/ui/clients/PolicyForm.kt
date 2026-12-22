package com.infer.adguardhome.ui.clients

import com.infer.adguardhome.data.api.DnsPolicy
import com.infer.adguardhome.data.api.PolicyRewrite
import java.net.Inet6Address
import java.net.InetAddress
import java.security.SecureRandom
import java.time.OffsetDateTime

internal fun randomId() = ByteArray(16).also { SecureRandom().nextBytes(it) }
    .joinToString("") { "%02x".format(it) }

internal val clientLabel = Regex("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?")

private fun domain(input: String, wildcard: Boolean = true): Boolean {
    val host = input.lowercase().removeSuffix(".").let { if (wildcard) it.removePrefix("*.") else it }
    return host.length <= 253 && host.split('.').all(clientLabel::matches)
}

private fun String.entries() = lines().map(String::trim).filter(String::isNotEmpty)

internal data class PolicyForm(
    val rate: String, val burst: String, val daily: String, val monthly: String,
    val disabled: Boolean, val expires: String, val allowed: String, val blocked: String,
    val records: String,
) {
    constructor(p: DnsPolicy) : this(
        p.rate.toString(), p.burst.toString(), p.daily.toString(), p.monthly.toString(),
        p.disabled, p.expires, p.allowed.joinToString("\n"), p.blocked.joinToString("\n"),
        p.rewrites.joinToString("\n") { "${it.domain} ${it.type} ${it.answer}".trimEnd() },
    )

    fun parse(): DnsPolicy {
        fun number(value: String, max: Long): Long {
            val n = value.ifBlank { "0" }.toLongOrNull()
            require(n != null && n in 0..max) { "Введите целое число от 0 до $max" }
            return n
        }
        val qps = number(rate, 100000).toInt()
        val capacity = number(burst, 100000).toInt()
        require(qps > 0 || capacity == 0) { "Для burst задайте скорость" }
        val until = expires.trim()
        require(until.isEmpty() || (Regex("""\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(\.\d+)?(Z|[+-]\d\d:\d\d)""").matches(until)
            && runCatching { OffsetDateTime.parse(until) }.isSuccess)) { "Укажите дату и время RFC3339 с часовым поясом" }
        fun domains(value: String) = value.entries().also {
            require(it.size <= 10000 && it.all { name -> domain(name) }) { "Проверьте домены (до 10 000 строк)" }
        }
        val seen = mutableMapOf<String, MutableSet<String>>()
        val rewrites = records.entries().mapIndexed { i, line ->
            val parts = line.split(Regex("\\s+"))
            val name = parts.first().lowercase().removeSuffix(".")
            val type = parts.getOrNull(1)?.uppercase().orEmpty()
            val answer = parts.getOrNull(2).orEmpty()
            val types = seen.getOrPut(name) { mutableSetOf() }
            val valid = when (type) {
                "A" -> answer.split('.').let { octets ->
                    octets.size == 4 && octets.all { it.toIntOrNull()?.let { n -> n in 0..255 && n.toString() == it } == true }
                }
                "AAAA" -> ':' in answer && answer.matches(Regex("[A-Fa-f0-9:.]+")) &&
                    runCatching { InetAddress.getByName(answer) is Inet6Address }.getOrDefault(false)
                "CNAME" -> domain(answer, false) && answer.lowercase().removeSuffix(".") != name
                "NXDOMAIN" -> parts.size == 2
                else -> false
            }
            require(i < 1000 && parts.size <= 3 && domain(name) && valid && types.add(type) &&
                (types.size == 1 || types == setOf("A", "AAAA"))) { "Проверьте перезапись №${i + 1} и конфликты записей" }
            PolicyRewrite(name, type, answer)
        }
        return DnsPolicy(qps, capacity, number(daily, 1_000_000_000_000), number(monthly, 1_000_000_000_000),
            disabled, until, domains(allowed), domains(blocked), rewrites)
    }
}
