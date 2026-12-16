package org.example.vinetka_design

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration
class DataInitializer(
    @Value("\${app.admin.username}") private val adminUsername: String,
    @Value("\${app.admin.password}") private val adminPassword: String
) {

    @Bean
    fun initData(
        userRepository: UserRepository,
        passwordEncoder: PasswordEncoder
    ): CommandLineRunner {
        return CommandLineRunner {
            val admin = userRepository.findByUsername(adminUsername)
            if (admin == null) {
                userRepository.save(
                    User(
                        username = adminUsername,
                        password = passwordEncoder.encode(adminPassword)!!
                    )
                )
                println("Admin yaratildi: $adminUsername")
            } else if (!passwordEncoder.matches(adminPassword, admin.password)) {
                // .env dagi parol o'zgargan bo'lsa, bazadagisini ham yangilaymiz
                admin.password = passwordEncoder.encode(adminPassword)!!
                userRepository.save(admin)
                println("Admin paroli yangilandi: $adminUsername")
            }
        }
    }
}