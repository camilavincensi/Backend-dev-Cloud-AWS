package br.pucpr.authserver.users.requests

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class LoginRequest(

    @Email
    val email: String?,

    @NotBlank
    val password: String?,

    val phone: String?,

    val uuid: String?
)
