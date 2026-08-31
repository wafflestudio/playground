package com.waffle.playground.assignment

/**
 * [과제2] 문자열 계산기.
 *
 * 규약:
 *   - 빈 문자열이면 0
 *   - "1,2,3" 처럼 쉼표로 구분된 숫자들의 합
 *   - 공백이 섞여도 처리 ("4, 6" → 10)
 *   - 음수가 포함되면 IllegalArgumentException
 */
class StringCalculator {
    fun add(input: String): Int {
        if (input.isBlank()) return 0
        val numbers = input.split(",").map { it.trim().toInt() }
        val negatives = numbers.filter { it < 0 }
        require(negatives.isEmpty()) { "음수는 허용되지 않습니다: $negatives" }
        return numbers.sum()
    }
}
