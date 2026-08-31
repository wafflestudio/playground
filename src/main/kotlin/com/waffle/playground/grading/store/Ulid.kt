package com.waffle.playground.grading.store

import java.security.SecureRandom
import java.time.Instant

/**
 * 최소 구현 ULID. 시간 프리픽스라 정렬 = 생성순이 되고, DB 인덱스에 유리하다.
 * 외부 의존성을 늘리지 않으려고 26자 Crockford base32 만 직접 만든다.
 */
object Ulid {
    private const val ENCODING = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private val random = SecureRandom()

    fun next(now: Instant = Instant.now()): String {
        val ts = now.toEpochMilli()
        val sb = StringBuilder(26)

        // 48비트 타임스탬프 → 10자
        var t = ts
        val time = CharArray(10)
        for (i in 9 downTo 0) {
            time[i] = ENCODING[(t and 0x1F).toInt()]
            t = t shr 5
        }
        sb.append(time)

        // 80비트 랜덤 → 16자
        for (i in 0 until 16) sb.append(ENCODING[random.nextInt(32)])
        return sb.toString()
    }
}
