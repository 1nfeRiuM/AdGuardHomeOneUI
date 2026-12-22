package com.infer.adguardhome.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DnsPolicy(
    val rate: Int = 0,
    val burst: Int = 0,
    val daily: Long = 0,
    val monthly: Long = 0,
    val disabled: Boolean = false,
    val expires: String = "",
    @SerialName("allowed_domains") val allowed: List<String> = emptyList(),
    @SerialName("blocked_domains") val blocked: List<String> = emptyList(),
    val rewrites: List<PolicyRewrite> = emptyList(),
)

@Serializable
data class PolicyRewrite(val domain: String, val type: String, val answer: String = "")

@Serializable
data class PolicyUsage(
    val accepted: Long = 0,
    val rejected: Long = 0,
    val today: Long = 0,
    @SerialName("this_month") val month: Long = 0,
)
