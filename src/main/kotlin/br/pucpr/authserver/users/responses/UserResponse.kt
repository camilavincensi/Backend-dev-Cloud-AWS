package br.pucpr.authserver.users.responses

import br.pucpr.authserver.users.User

class UserResponse(user: User) {
    val id = user.id
    val phone = user.phone
    val username = user.username
    val birthDate = user.birthDate
    val avatar = user.avatar
    val name = user.name
    val description = user.description
    val active = user.active
    val roles = user.roles.map { it.name }
}
