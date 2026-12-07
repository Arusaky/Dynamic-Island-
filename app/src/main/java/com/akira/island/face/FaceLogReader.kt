package com.akira.island.face

import java.io.EOFException
import java.io.InputStream

/** logd supplies UID/PID; applications cannot authenticate their messages by spoofing a tag. */
internal class SystemLogRecord(val uid: Int, val pid: Int, val wallMs: Long, val tag: String, val message: String)
internal data class FaceLogSources(val serverPid: Int, val uiPid: Int, val uiUid: Int, val keyPid: Int, val user: Int)

/** Fixed Android logger_entry format. Unknown/old headers fail closed, never fall back to raw text. */
internal object FaceLogReader {
    fun read(input: InputStream): SystemLogRecord? {
        val first = input.read()
        if (first < 0) return null
        val header = ByteArray(64)
        header[0] = first.toByte()
        readFully(input, header, 1, 3)
        val length = leShort(header, 0)
        val headerSize = leShort(header, 2)
        require(headerSize in 28..64 && length in 3..16_384) { "Unsupported system event format" }
        readFully(input, header, 4, headerSize - 4)
        val pid = leInt(header, 4)
        val seconds = leInt(header, 12).toLong() and 0xffffffffL
        val nanos = leInt(header, 16).toLong() and 0xffffffffL
        val uid = leInt(header, 24)
        require(nanos < 1_000_000_000L) { "Invalid event time" }
        val payload = ByteArray(length)
        readFully(input, payload, 0, length)
        val endTag = payload.indexOf(0.toByte())
        require(endTag in 2 until payload.size) { "Invalid event tag" }
        val tag = String(payload, 1, endTag - 1, Charsets.UTF_8)
        val start = endTag + 1
        val end = (start until payload.size).firstOrNull { payload[it] == 0.toByte() } ?: payload.size
        return SystemLogRecord(uid, pid, seconds * 1_000 + nanos / 1_000_000, tag,
            String(payload, start, end - start, Charsets.UTF_8))
    }
    private fun leShort(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xff) or ((b[off + 1].toInt() and 0xff) shl 8)
    private fun leInt(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xff) or
            ((b[off + 1].toInt() and 0xff) shl 8) or
            ((b[off + 2].toInt() and 0xff) shl 16) or
            ((b[off + 3].toInt() and 0xff) shl 24)
    private fun readFully(input: InputStream, target: ByteArray, start: Int, count: Int) {
        var offset = start
        val limit = start + count
        while (offset < limit) {
            val n = input.read(target, offset, limit - offset)
            if (n < 0) throw EOFException()
            if (n > 0) offset += n
        }
    }
}

/** Original strict parser for documented AOSP message fields. Unknown OEM formats are ignored. */
internal class FaceLogParser(private val sources: FaceLogSources) {
    fun parse(record: SystemLogRecord): FaceSignal? {
        val m = record.message
        if (m.length > 8_192) return null
        if (sources.serverPid > 0 && record.pid == sources.serverPid && record.uid == 1000 &&
            record.tag == "Biometrics/AuthenticationClient") {
            val result = authentication.matchEntire(m) ?: return null
            if (result.groupValues[3] != "com.android.systemui" || result.groupValues[4] != "false") return null
            if (field(m, "userId")?.toIntOrNull() != sources.user) return null
            val face = result.groupValues[5].contains(".face.")
            if (result.groupValues[1] != "true") return if (face) FaceSignal.REJECTED else null
            if ((result.groupValues[2].toLongOrNull() ?: 0L) <= 0) return null
            return if (face) FaceSignal.ACCEPTED else FaceSignal.OTHER_UNLOCK
        }
        if (sources.uiPid > 0 && sources.uiUid >= 1000 && record.pid == sources.uiPid && record.uid == sources.uiUid &&
            record.tag == "BiometricStatusRepositoryImpl") {
            val result = state.matchEntire(m) ?: return null
            val body = result.groupValues[2]
            val type = field(body, "biometricSourceType") ?: return null
            val reason = field(body, "requestReason") ?: return null
            if (type !in biometricTypes) return null
            if (reason != "DeviceEntryAuthentication" && !(result.groupValues[1] == "Stopped" && reason == "NotRunning")) return null
            val user = field(body, "userId")?.toIntOrNull()
            if (result.groupValues[1] in userCheckedStates && user != sources.user) return null
            if (type == "FINGERPRINT") return if (result.groupValues[1] == "Succeeded") FaceSignal.OTHER_UNLOCK else null
            return when (result.groupValues[1]) {
                "Started" -> FaceSignal.START
                "Succeeded" -> FaceSignal.ACCEPTED
                "Failed", "Error" -> FaceSignal.REJECTED
                "Stopped" -> FaceSignal.STOPPED
                else -> null
            }
        }
        // Positive non-credential entry is required; absence of a credential message proves nothing.
        if (sources.keyPid > 0 && record.pid == sources.keyPid && record.uid == 1017 && record.tag == "keystore2") {
            val match = credential.find(m) ?: return null
            if (match.groupValues[1].toIntOrNull() == sources.user) {
                return if (match.groupValues[2] == "true") FaceSignal.OTHER_UNLOCK else FaceSignal.NON_CREDENTIAL_ENTRY
            }
        }
        return null
    }
    private fun field(body: String, key: String): String? {
        val pattern = fieldPatterns[key] ?: Regex("(?:^|[, {])$key=([^,)}]+)")
        val matches = pattern.findAll(body).toList()
        return matches.singleOrNull()?.groupValues?.get(1)?.trim()
    }
    private companion object {
        val authentication = Regex("onAuthenticated\\((true|false)\\), ID:(-?\\d+), Owner: ([A-Za-z0-9_.]+), isBP: (true|false), .*clientMonitor: \\{\\[\\d+\\] (com\\.android\\.server\\.biometrics\\.sensors\\.(?:face|fingerprint)\\.(?:aidl|hidl)\\.[A-Za-z]*AuthenticationClient), .*\\}")
        val state = Regex("authenticationState updated: (Started|Succeeded|Failed|Error|Stopped)\\((.*)\\)")
        val credential = Regex("on_device_unlocked\\(user_id=(\\d+), password\\.is_some\\(\\)=(true|false)\\)")
        val fieldPatterns = mapOf(
            "userId" to Regex("(?:^|[, {])userId=([^,)}]+)"),
            "biometricSourceType" to Regex("(?:^|[, {])biometricSourceType=([^,)}]+)"),
            "requestReason" to Regex("(?:^|[, {])requestReason=([^,)}]+)"),
        )
        val biometricTypes = setOf("FACE", "FINGERPRINT")
        val userCheckedStates = setOf("Succeeded", "Failed")
    }
}
