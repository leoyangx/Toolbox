package com.example.network

import java.io.EOFException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException

object NetworkErrorFormatter {

    /**
     * Converts raw JVM/OkHttp network exceptions (such as "Connection reset") into
     * clear, actionable Chinese user-facing messages while preserving already-localized
     * security/validation errors.
     */
    fun toUserMessage(error: Throwable, fallback: String = "网络请求失败，请稍后重试"): String {
        val rawMsg = error.message?.trim().orEmpty()
        if (isAlreadyLocalizedMessage(rawMsg)) {
            return rawMsg
        }
        val lower = rawMsg.lowercase()

        return when {
            lower.contains("connection reset") || lower.contains("reset by peer") ||
                lower.contains("software caused connection abort") || lower.contains("broken pipe") ->
                "连接被网络或服务器重置，请检查网络环境（如目标站点需代理访问）后重试"

            error is SocketTimeoutException || error is InterruptedIOException ||
                lower.contains("timeout") || lower.contains("timed out") ->
                "请求超时，请检查网络连接或稍后重试"

            error is SSLHandshakeException || lower.contains("handshake") ->
                "安全连接握手失败，可能受网络干扰或证书异常影响"

            error is SSLException || lower.contains("ssl") ->
                "HTTPS 安全连接异常，请稍后重试或切换网络环境"

            error is ConnectException || lower.contains("failed to connect") ||
                lower.contains("connection refused") ->
                "无法连接到目标服务器，请确认网络畅通后重试"

            error is UnknownHostException || lower.contains("unable to resolve host") ||
                lower.contains("no address associated with hostname") ->
                "域名解析失败，请检查订阅地址或当前 DNS / 网络设置"

            error is EOFException || lower.contains("unexpected end of stream") ->
                "服务器提前断开了连接，请稍后重试"

            error is SocketException ->
                "网络连接中断，请检查网络状态后重试"

            rawMsg.startsWith("HTTP ") -> {
                val code = rawMsg.removePrefix("HTTP ").trim()
                when (code) {
                    "403" -> "订阅源拒绝访问（HTTP 403），可能存在地区或防爬限制"
                    "404" -> "未找到该订阅源（HTTP 404），请检查地址是否失效"
                    "429" -> "请求过于频繁（HTTP 429），请稍后再试"
                    in listOf("500", "502", "503", "504") ->
                        "订阅源服务器暂时不可用（HTTP $code），请稍后重试"
                    else -> "订阅源返回异常状态（HTTP $code）"
                }
            }

            rawMsg.isNotBlank() && !containsMostlyAsciiError(rawMsg) -> rawMsg
            else -> fallback
        }
    }

    private fun isAlreadyLocalizedMessage(msg: String): Boolean {
        if (msg.isBlank()) return false
        return msg.startsWith("已拦截") ||
            msg.startsWith("出于安全限制") ||
            msg.startsWith("域名解析失败") ||
            msg.startsWith("未解析到") ||
            msg.startsWith("订阅源") ||
            msg.startsWith("非法跳转")
    }

    private fun containsMostlyAsciiError(msg: String): Boolean {
        val hasChinese = msg.any { it.code in 0x4E00..0x9FFF }
        return !hasChinese
    }
}
