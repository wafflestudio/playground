package com.waffle.playground

import com.waffle.playground.grading.domain.SubmissionStatus
import com.waffle.playground.grading.store.Ulid
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/**
 * 채점용 테스트. 학생 레포의 src/test 를 이 파일로 교체한 뒤 실행된다.
 * playground 의 src/main 구현(Ulid, SubmissionStatus)이 규약을 지키는지 본다.
 */
class Assignment1Test {

    @Test
    fun `ULID 는 26자다`() {
        assertEquals(26, Ulid.next().length)
    }

    @Test
    fun `ULID 는 Crockford base32 문자만 쓴다`() {
        val valid = Regex("^[0-9A-HJKMNP-TV-Z]{26}$")
        repeat(50) {
            val id = Ulid.next()
            assertTrue(valid.matches(id), "잘못된 문자 포함: $id")
        }
    }

    @Test
    fun `ULID 는 매번 다르다`() {
        assertNotEquals(Ulid.next(), Ulid.next())
    }

    @Test
    fun `ULID 는 시간순 정렬이 생성순과 같다`() {
        val a = Ulid.next(java.time.Instant.ofEpochMilli(1_000_000))
        val b = Ulid.next(java.time.Instant.ofEpochMilli(2_000_000))
        assertTrue(a < b, "시간이 큰 쪽이 사전순으로도 뒤여야 한다")
    }

    @Test
    fun `알 수 없는 상태는 ERROR 로 파싱된다`() {
        assertEquals(SubmissionStatus.ERROR, SubmissionStatus.from("NONSENSE"))
    }

    @Test
    fun `정상 상태 문자열은 그대로 파싱된다`() {
        assertEquals(SubmissionStatus.SUCCEEDED, SubmissionStatus.from("SUCCEEDED"))
    }
}
