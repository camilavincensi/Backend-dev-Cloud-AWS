package br.pucpr.authserver.users

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.avatar")
data class AvatarProperties(
    val bucket: String = "",
    val region: String = "us-east-1",
    val publicBaseUrl: String = ""
)
