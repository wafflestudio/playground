package com.waffle.playground.web

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping

@Controller
class HomeController(
    @param:Value("\${spring.application.name}") private val appName: String,
) {
    @GetMapping("/")
    fun home(model: Model): String {
        model.addAttribute("appName", appName)
        model.addAttribute("now", LocalDateTime.now().format(FORMATTER))
        model.addAttribute("javaVersion", System.getProperty("java.version"))
        model.addAttribute("endpoints", ENDPOINTS)
        return "home"
    }

    companion object {
        private val FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

        private val ENDPOINTS = listOf(
            Endpoint("GET", "/", "이 페이지", false),
            Endpoint("POST", "/v1/grade", "채점 요청 (GitHub OIDC 토큰 필요)", true),
        )
    }

    data class Endpoint(
        val method: String,
        val path: String,
        val description: String,
        val secured: Boolean,
    )
}
