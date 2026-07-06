package br.pucpr.authserver.users

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import org.springframework.web.util.UriComponentsBuilder
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URI
import java.security.MessageDigest
import javax.imageio.ImageIO

@Service
class AvatarService(
    private val properties: AvatarProperties,
    private val s3Client: S3Client
) {
    private val restClient = RestClient.builder().build()

    fun refreshAvatar(user: User): String? {
        if (properties.bucket.isBlank()) {
            log.warn("Avatar upload skipped for user=${user.id}: app.avatar.bucket is not configured")
            return user.avatar
        }

        val avatar = convertToPng(findAvatar(user))
        val key = "avatars/users/${user.id ?: "new"}.png"

        s3Client.putObject(
            PutObjectRequest.builder()
                .bucket(properties.bucket)
                .key(key)
                .contentType("image/png")
                .build(),
            RequestBody.fromBytes(avatar)
        )

        return publicUrl(key)
    }

    private fun findAvatar(user: User): ByteArray =
        download(gravatarUri(user.email)) ?: download(uiAvatarUri(user))
        ?: throw IllegalStateException("Could not generate avatar for user=${user.id}")

    private fun gravatarUri(email: String): URI {
        val hash = sha256(email.trim().lowercase())
        return UriComponentsBuilder
            .fromUriString("https://gravatar.com/avatar/$hash")
            .queryParam("s", "256")
            .queryParam("r", "g")
            .queryParam("d", "404")
            .build()
            .toUri()
    }

    private fun uiAvatarUri(user: User): URI {
        val displayName = user.name.ifBlank { user.username.ifBlank { user.email.substringBefore("@") } }
        return UriComponentsBuilder
            .fromUriString("https://ui-avatars.com/api/")
            .queryParam("name", displayName)
            .queryParam("size", "256")
            .queryParam("background", "0D8ABC")
            .queryParam("color", "fff")
            .queryParam("bold", "true")
            .queryParam("format", "png")
            .build()
            .encode()
            .toUri()
    }

    private fun download(uri: URI): ByteArray? =
        try {
            restClient.get()
                .uri(uri)
                .exchange { _, response ->
                    if (response.statusCode.is2xxSuccessful) {
                        response.body.readAllBytes()
                    } else {
                        null
                    }
                }
        } catch (ex: Exception) {
            log.warn("Avatar download failed from $uri: ${ex.message}")
            null
        }

    private fun convertToPng(bytes: ByteArray): ByteArray {
        val image = ImageIO.read(ByteArrayInputStream(bytes)) ?: return bytes
        val output = ByteArrayOutputStream()
        ImageIO.write(image, "png", output)
        return output.toByteArray()
    }

    private fun publicUrl(key: String): String {
        val baseUrl = properties.publicBaseUrl.trimEnd('/')
        if (baseUrl.isNotBlank()) return "$baseUrl/$key"

        return "https://${properties.bucket}.s3.${properties.region}.amazonaws.com/$key"
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    companion object {
        private val log = LoggerFactory.getLogger(AvatarService::class.java)
    }
}
