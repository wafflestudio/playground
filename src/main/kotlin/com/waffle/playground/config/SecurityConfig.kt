package com.waffle.playground.config

import com.waffle.playground.grading.oidc.GitHubOidcProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import jakarta.servlet.DispatcherType
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableConfigurationProperties(GitHubOidcProperties::class)
class SecurityConfig {

    /**
     * jwk-set-uri 를 직접 지정한다. issuer-uri 를 쓰면 애플리케이션 기동 시점에
     * OIDC discovery 를 호출하므로, 네트워크가 막힌 환경에서 부팅이 실패한다.
     * 대신 발급자 검증은 아래 validator 로 명시적으로 건다.
     */
    @Bean
    fun jwtDecoder(properties: GitHubOidcProperties): JwtDecoder {
        val decoder = NimbusJwtDecoder
            .withJwkSetUri(properties.jwkSetUri)
            .build()

        decoder.setJwtValidator(
            DelegatingOAuth2TokenValidator(
                // 만료/nbf + 발급자 검증
                JwtValidators.createDefaultWithIssuer(properties.issuer),
                audienceValidator(properties.audience),
            ),
        )
        return decoder
    }

    /**
     * GitHub 은 워크플로우가 요청한 값을 그대로 aud 에 넣어준다.
     * 지정하지 않으면 레포 소유자 URL 이 들어가므로, 우리 값인지 반드시 확인해야
     * 다른 서비스용으로 발급된 토큰이 흘러들어오는 것을 막을 수 있다.
     */
    private fun audienceValidator(expected: String) = OAuth2TokenValidator<Jwt> { jwt ->
        if (jwt.audience?.contains(expected) == true) {
            OAuth2TokenValidatorResult.success()
        } else {
            OAuth2TokenValidatorResult.failure(
                OAuth2Error(
                    "invalid_token",
                    "audience 가 일치하지 않습니다. 기대값=$expected 실제=${jwt.audience}",
                    null,
                ),
            )
        }
    }

    @Bean
    fun securityFilterChain(http: HttpSecurity, jwtDecoder: JwtDecoder): SecurityFilterChain =
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
                    .requestMatchers("/", "/submissions/**", "/favicon.ico", "/css/**", "/js/**", "/images/**").permitAll()
                    .requestMatchers("/v1/**").authenticated()
                    .anyRequest().denyAll()
            }
            .oauth2ResourceServer { oauth ->
                oauth.jwt { jwt -> jwt.decoder(jwtDecoder) }
            }
            .build()
}
