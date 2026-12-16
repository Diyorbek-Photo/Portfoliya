package org.example.vinetka_design
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/vinetkas")
class VinetkaController(private val service: VinetkaService) {

    @GetMapping
    fun getAll(): List<Vinetka> = service.getAll()

    @PostMapping
    fun create(@RequestBody vinetka: Vinetka): Vinetka = service.create(vinetka)

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @RequestBody vinetka: Vinetka): Vinetka =
        service.update(id, vinetka)

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long) = service.delete(id)
}
data class LoginRequest(val username: String, val password: String)

data class LoginResponse(val ok: Boolean, val token: String, val username: String)

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authenticationManager: AuthenticationManager,
    private val jwtUtil: JwtUtil
) {

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): LoginResponse {
        authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken(request.username, request.password)
        )
        return LoginResponse(
            ok = true,
            token = jwtUtil.generateToken(request.username),
            username = request.username
        )
    }
}