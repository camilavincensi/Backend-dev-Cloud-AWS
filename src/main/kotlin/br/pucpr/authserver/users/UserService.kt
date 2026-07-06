package br.pucpr.authserver.users

import br.pucpr.authserver.exception.NotFoundException
import br.pucpr.authserver.exception.UnauthorizedException
import br.pucpr.authserver.exceptions.BadRequestException
import br.pucpr.authserver.roles.RoleRepository
import br.pucpr.authserver.security.Jwt
import br.pucpr.authserver.users.responses.LoginResponse
import br.pucpr.authserver.users.responses.UpdateUserResponse
import br.pucpr.authserver.users.responses.UserResponse
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import java.time.LocalDate
import kotlin.random.Random

@Service
class UserService(
    val repository: UserRepository,
    val roleRepository: RoleRepository,
    val jwt: Jwt,
    val avatarService: AvatarService
) {
    fun insert(user: User): User {
        if (repository.findByEmail(user.email) != null) {
            throw BadRequestException("User already exists")
        }
        validateUniquePhone(user.phone, user.id)
        validateUniqueUsername(user.username, user.id)

        val saved = repository.save(user)
        saved.avatar = avatarService.refreshAvatar(saved)
        return repository.save(saved)
    }

    fun findAll(dir: SortDir = SortDir.ASC) = when (dir) {
        SortDir.ASC -> repository.findAll(Sort.by("name").ascending())
        SortDir.DESC -> repository.findAll(Sort.by("name").descending())
    }

    fun findByIdOrNull(id: Long) = repository.findByIdOrNull(id)
    fun findById(id: Long) = repository.findByIdOrNull(id) ?: throw NotFoundException(id)

    fun delete(id: Long) {
        val user = findById(id)
        if (user.isAdmin() && repository.findByRole("ADMIN").size == 1) {
            throw BadRequestException("Cannot delete the last admin")
        }
        repository.delete(user)
        log.info("User $id deleted successfully")
    }

    fun findByRole(role: String) = repository.findByRole(role)

    fun addRole(id: Long, roleName: String): Boolean {
        val upperRole = roleName.uppercase()
        val user = findById(id)
        if (user.roles.any { it.name == upperRole }) return false

        val role = roleRepository.findByName(upperRole) ?: throw BadRequestException("Role $upperRole not found")

        user.roles.add(role)
        repository.save(user)
        log.info("User $id successfully added to role $role")
        return true
    }

    fun requestUpdate(
        id: Long,
        name: String?,
        description: String?,
        phone: String?,
        username: String?,
        birthDate: LocalDate?
    ): String? {
        val user = findById(id)
        val nextName = name?.trim()?.takeIf { it.isNotBlank() } ?: user.name
        val nextDescription = description?.trim() ?: user.description
        val nextPhone = phone?.trim()?.takeIf { it.isNotBlank() } ?: user.phone
        val nextUsername = username?.trim()?.takeIf { it.isNotBlank() } ?: user.username
        val nextBirthDate = birthDate ?: user.birthDate

        if (
            user.name == nextName &&
            user.description == nextDescription &&
            user.phone == nextPhone &&
            user.username == nextUsername &&
            user.birthDate == nextBirthDate
        ) {
            return null
        }

        validateUniquePhone(nextPhone, user.id)
        validateUniqueUsername(nextUsername, user.id)

        val code = Random.nextInt(100000, 999999).toString()
        user.pendingName = nextName
        user.pendingDescription = nextDescription
        user.pendingPhone = nextPhone
        user.pendingUsername = nextUsername
        user.pendingBirthDate = nextBirthDate
        user.updateConfirmationCode = code
        repository.save(user)

        log.info("Update confirmation code generated for user=${user.id}: $code")
        return code
    }

    fun confirmUpdate(id: Long, code: String): User {
        val user = findById(id)

        if (user.updateConfirmationCode == null) {
            throw NotFoundException("No pending update found for this user")
        }

        if (user.updateConfirmationCode != code) {
            throw UnauthorizedException("Invalid update confirmation code")
        }

        user.name = user.pendingName ?: user.name
        user.description = user.pendingDescription ?: user.description
        user.phone = user.pendingPhone ?: user.phone
        user.username = user.pendingUsername ?: user.username
        user.birthDate = user.pendingBirthDate ?: user.birthDate
        user.avatar = avatarService.refreshAvatar(user)
        user.pendingName = null
        user.pendingDescription = null
        user.pendingPhone = null
        user.pendingUsername = null
        user.pendingBirthDate = null
        user.updateConfirmationCode = null
        repository.save(user)

        log.info("User ${user.id} updated after confirmation")
        return user
    }

    fun refreshAvatar(id: Long): User {
        val user = findById(id)
        user.avatar = avatarService.refreshAvatar(user)
        repository.save(user)
        log.info("Avatar refreshed for user=${user.id}")
        return user
    }

    fun validateCredentials(email: String, password: String): User {
        log.info("Validating credentials for email=$email")
        val user = repository.findByEmail(email) ?: throw UnauthorizedException("User $email not found")

        if (user.password != password) {
            log.warn("Invalid password for email=$email")
            throw UnauthorizedException("Invalid password")
        }

        log.info("Credentials valid for user=${user.id}")
        return user
    }

    fun login(email: String, password: String, phone: String, uuid: String): Any {
        val user = validateCredentials(email, password)

        log.info("Login confirmation requested for user=${user.id}, phone=$phone, uuid=$uuid")

        if (user.active && user.phone == phone && user.uuid == uuid) {
            log.info("User ${user.id} is already confirmed for this phone and uuid")
            return LoginResponse(
                token = jwt.createToken(user),
                UserResponse(user)
            )
        }

        val code = sendConfirmation(user, phone, uuid)
        return UpdateUserResponse("Verification code sent", code)
    }

    fun confirm(phone: String, uuid: String, code: String): LoginResponse {
        log.info("Confirm request received for phone=$phone, uuid=$uuid, code=$code")
        val user = repository.findByPhoneAndPendingUuid(phone, uuid)
            ?: run {
                log.warn("No pending confirmation found for phone=$phone and uuid=$uuid")
                throw NotFoundException("Confirmation code not found for this phone and uuid")
            }

        if (user.confirmationCode != code) {
            log.warn("Invalid confirmation code for user=${user.id}. expected=${user.confirmationCode}, received=$code")
            throw UnauthorizedException("Invalid confirmation code")
        }

        user.uuid = uuid
        user.pendingUuid = null
        user.confirmationCode = null
        user.active = true
        repository.save(user)

        log.info("User ${user.id} confirmed successfully and logged in")
        return LoginResponse(
            token = jwt.createToken(user),
            UserResponse(user)
        )
    }

    private fun sendConfirmation(user: User, phone: String, uuid: String): String {
        val code = Random.nextInt(100000, 999999).toString()
        user.phone = phone
        user.pendingUuid = uuid
        user.confirmationCode = code
        repository.save(user)
        log.info("Confirmation code generated for user=${user.id}, phone=$phone, uuid=$uuid: $code")
        return code
    }

    private fun validateUniquePhone(phone: String, currentUserId: Long?) {
        repository.findByPhone(phone)?.let {
            if (it.id != currentUserId) {
                throw BadRequestException("Phone already exists")
            }
        }
    }

    private fun validateUniqueUsername(username: String, currentUserId: Long?) {
        repository.findByUsername(username)?.let {
            if (it.id != currentUserId) {
                throw BadRequestException("Username already exists")
            }
        }
    }

    companion object {
        val log = LoggerFactory.getLogger(UserService::class.java)
    }
}
