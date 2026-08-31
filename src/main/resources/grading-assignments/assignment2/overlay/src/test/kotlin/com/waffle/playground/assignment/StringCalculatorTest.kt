package com.waffle.playground.assignment

import kotlin.test.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * 채점용 테스트. 학생이 구현한 StringCalculator.add() 를 검증한다.
 * 규약:
 *   - 빈 문자열이면 0
 *   - 쉼표로 구분된 숫자들의 합
 *   - 음수가 있으면 IllegalArgumentException
 */
class StringCalculatorTest {

    private val calc = StringCalculator()

    @Test
    fun `빈 문자열은 0`() {
        assertEquals(0, calc.add(""))
    }

    @Test
    fun `숫자 하나면 그 값`() {
        assertEquals(7, calc.add("7"))
    }

    @Test
    fun `쉼표로 구분된 여러 숫자의 합`() {
        assertEquals(6, calc.add("1,2,3"))
    }

    @Test
    fun `공백이 섞여도 처리한다`() {
        assertEquals(10, calc.add("4, 6"))
    }

    @Test
    fun `음수가 있으면 예외`() {
        assertThrows<IllegalArgumentException> { calc.add("1,-2,3") }
    }
}
