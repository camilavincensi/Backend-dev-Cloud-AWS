package br.pucpr.authserver.users.requests

import jakarta.validation.constraints.NotBlank

data class ConfirmUpdateRequest(
    @NotBlank
    val code: String?
)
