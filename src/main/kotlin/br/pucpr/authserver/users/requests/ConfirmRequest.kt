package br.pucpr.authserver.users.requests

import jakarta.validation.constraints.NotBlank

data class ConfirmRequest(
    @NotBlank
    val phone: String?,

    @NotBlank
    val uuid: String?,

    @NotBlank
    val code: String?
)