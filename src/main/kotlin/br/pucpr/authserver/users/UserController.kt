package br.pucpr.authserver.users

import br.pucpr.authserver.exception.ForbiddenException
import br.pucpr.authserver.security.UserToken
import br.pucpr.authserver.users.requests.ConfirmRequest
import br.pucpr.authserver.users.requests.ConfirmUpdateRequest
import br.pucpr.authserver.users.requests.CreateUserRequest
import br.pucpr.authserver.users.requests.LoginRequest
import br.pucpr.authserver.users.requests.UpdateUserRequest
import br.pucpr.authserver.users.responses.LoginResponse
import br.pucpr.authserver.users.responses.UpdateUserResponse
import br.pucpr.authserver.users.responses.UserResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/users")
class UserController(val service: UserService) {
    @GetMapping
    fun list(
        @RequestParam sortDir: String? = null,
        @RequestParam role: String? = null
    ): ResponseEntity<List<UserResponse>> {
        val users = if (role != null) service.findByRole(role)
        else service.findAll(SortDir.find(sortDir ?: "ASC"))
        return users
            .map { UserResponse(it) }
            .let { ResponseEntity.ok(it) }
    }

    @PostMapping("/confirm")
    fun confirm(
        @RequestBody request: ConfirmRequest
    ) = service.confirm(request.phone!!, request.uuid!!, request.code!!)

    @PostMapping
    fun insert(
        @Valid @RequestBody user: CreateUserRequest
    ) = service.insert(user.toUser())
        .let { UserResponse(it) }
        .let { ResponseEntity.status(HttpStatus.CREATED).body(it) }

    @PostMapping("/login")
    fun login(
        @Valid @RequestBody login: LoginRequest
    ): ResponseEntity<Any> {
        val phone = login.phone?.takeIf { it.isNotBlank() }
        val uuid = login.uuid?.takeIf { it.isNotBlank() }

        if (phone == null || uuid == null) {
            service.validateCredentials(login.email!!, login.password!!)
            return ResponseEntity.ok().build()
        }

        return when (val result = service.login(login.email!!, login.password!!, phone, uuid)) {
            is LoginResponse -> ResponseEntity.ok(result as Any)
            is UpdateUserResponse -> ResponseEntity.status(HttpStatus.ACCEPTED).body(result as Any)
            else -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
        }
    }

    @GetMapping("/{id}")
    fun getById(
        @PathVariable id: Long
    ) = service.findById(id)
        .let { UserResponse(it) }
        .let { ResponseEntity.ok(it) }

    @SecurityRequirement(name = "jwt-auth")
    @PutMapping("/{id}")
    fun updateUser(
        @PathVariable id: Long,
        @Valid @RequestBody user: UpdateUserRequest,
        auth: Authentication
    ): ResponseEntity<UpdateUserResponse> {
        validateUpdatePermission(id, auth)
        return service.requestUpdate(id, user.name, user.description, user.phone, user.username, user.birthDate)
            ?.let { UpdateUserResponse("Verification code sent", it) }
            ?.let { ResponseEntity.status(HttpStatus.ACCEPTED).body(it) }
            ?: ResponseEntity.noContent().build()
    }

    @SecurityRequirement(name = "jwt-auth")
    @PostMapping("/{id}/confirm-update")
    fun confirmUpdateUser(
        @PathVariable id: Long,
        @Valid @RequestBody request: ConfirmUpdateRequest,
        auth: Authentication
    ): ResponseEntity<UserResponse> {
        validateUpdatePermission(id, auth)
        return service.confirmUpdate(id, request.code!!)
            .let { UserResponse(it) }
            .let { ResponseEntity.ok(it) }
    }

    @SecurityRequirement(name = "jwt-auth")
    @DeleteMapping("/{id}/avatar")
    fun refreshAvatar(
        @PathVariable id: Long,
        auth: Authentication
    ): ResponseEntity<UserResponse> {
        validateUpdatePermission(id, auth)
        return service.refreshAvatar(id)
            .let { UserResponse(it) }
            .let { ResponseEntity.ok(it) }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "jwt-auth")
    @DeleteMapping("/{id}")
    fun delete(
        @PathVariable id: Long
    ) = service.delete(id)

    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "jwt-auth")
    @PutMapping("/{id}/roles/{role}")
    fun grant(
        @PathVariable id: Long,
        @PathVariable role: String
    ): ResponseEntity<Void> = service.addRole(id, role)
        .let {
            if (it) ResponseEntity.ok().build()
            else ResponseEntity.noContent().build()
        }

    private fun validateUpdatePermission(id: Long, auth: Authentication) {
        val token = auth.principal as? UserToken ?: throw ForbiddenException()
        if (token.id != id && !token.isAdmin) {
            throw ForbiddenException("Update is not allowed")
        }
    }
}
