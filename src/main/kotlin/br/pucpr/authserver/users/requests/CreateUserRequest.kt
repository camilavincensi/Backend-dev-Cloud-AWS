package br.pucpr.authserver.users.requests

import br.pucpr.authserver.users.User
import jakarta.validation.constraints.Email
import java.time.LocalDate

data class CreateUserRequest(

    @Email
    val email: String?,

    val password: String?,

    val phone: String?,

    val name: String?,

    val description: String?,

    val username: String?,

    val birthDate: LocalDate?
){
    fun toUser() = User(
        email = email!!,
        password = password!!,
        phone = phone!!,
        name = name!!,
        username = username ?: email!!,
        birthDate = birthDate,
        description = description ?: "",
        active = false
    )
}
