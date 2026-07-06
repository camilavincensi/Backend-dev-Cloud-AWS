package br.pucpr.authserver.users

import br.pucpr.authserver.roles.Role
import jakarta.persistence.*
import java.time.LocalDate

@Entity
@Table(name = "UserTable")
class User (

    @Id
    @GeneratedValue
    var id: Long? = null,

    @Column(unique = true)
    var email: String,

    var password: String,

    @Column(unique = true)
    var phone: String = "",

    @Column(unique = true)
    var username: String = "",

    var birthDate: LocalDate? = null,

    var avatar: String? = null,

    var uuid: String? = null,

    var pendingUuid: String? = null,

    var confirmationCode: String? = null,

    var updateConfirmationCode: String? = null,

    var pendingName: String? = null,

    var pendingDescription: String? = null,

    var pendingPhone: String? = null,

    var pendingUsername: String? = null,

    var pendingBirthDate: LocalDate? = null,

    var active: Boolean = false,

    var description: String = "",

    var name: String = "",

    @ManyToMany
    @JoinTable(
        name = "UserRole",
        joinColumns = [JoinColumn(name = "idUser")],
        inverseJoinColumns = [JoinColumn(name = "idRole")]
    )
    var roles: MutableSet<Role> = mutableSetOf()
) {
    @Transient
    fun isAdmin() = roles.any { it.name == "ADMIN" }
}
