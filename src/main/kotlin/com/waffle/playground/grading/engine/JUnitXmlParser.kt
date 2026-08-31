package com.waffle.playground.grading.engine

import com.waffle.playground.grading.domain.TestCaseResult
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.w3c.dom.Element

/** build/test-results/test/TEST-*.xml (JUnit 표준) 을 파싱한다. */
@Component
class JUnitXmlParser {
    private val log = LoggerFactory.getLogger(javaClass)

    fun parse(workspace: Path): List<TestCaseResult> {
        val dir = workspace.resolve("build/test-results/test")
        if (!Files.isDirectory(dir)) {
            log.warn("테스트 결과 디렉토리 없음: {}", dir)
            return emptyList()
        }
        val cases = mutableListOf<TestCaseResult>()
        var ordinal = 0

        val factory = DocumentBuilderFactory.newInstance().apply {
            // XXE 방지
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            isXIncludeAware = false
            isExpandEntityReferences = false
        }

        Files.list(dir).use { stream ->
            stream.filter { it.fileName.toString().endsWith(".xml") }.sorted().forEach { xml ->
                val doc = factory.newDocumentBuilder().parse(xml.toFile())
                val testcases = doc.getElementsByTagName("testcase")
                for (i in 0 until testcases.length) {
                    val tc = testcases.item(i) as Element
                    val className = tc.getAttribute("classname")
                    // JUnit 은 Kotlin 백틱 테스트명에 "()" 를 붙인다. 표시용으로 제거.
                    val name = tc.getAttribute("name").removeSuffix("()")
                    val timeMs = (tc.getAttribute("time").toDoubleOrNull()?.times(1000))?.toInt()

                    val failure = tc.getElementsByTagName("failure").item(0) as? Element
                    val error = tc.getElementsByTagName("error").item(0) as? Element
                    val problem = failure ?: error

                    cases += TestCaseResult(
                        className = className,
                        testName = name,
                        passed = problem == null,
                        durationMs = timeMs,
                        message = problem?.let {
                            val head = it.getAttribute("message")
                            val body = it.textContent?.trim().orEmpty()
                            listOf(head, body).filter { s -> s.isNotBlank() }
                                .joinToString("\n").take(8000)
                        },
                        ordinal = ordinal++,
                    )
                }
            }
        }
        return cases
    }
}
