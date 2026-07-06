package br.pucpr.authserver.users.requests

import java.time.LocalDate

data class UpdateUserRequest(
    val name: String?,
    val description: String?,
    val phone: String?,
    val username: String?,
    val birthDate: LocalDate?
)
