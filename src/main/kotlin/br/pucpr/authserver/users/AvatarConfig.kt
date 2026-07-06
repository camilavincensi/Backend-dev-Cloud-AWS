package br.pucpr.authserver.users

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client

@Configuration
@EnableConfigurationProperties(AvatarProperties::class)
class AvatarConfig {
    @Bean
    fun s3Client(properties: AvatarProperties): S3Client =
        S3Client.builder()
            .region(Region.of(properties.region))
            .build()
}
