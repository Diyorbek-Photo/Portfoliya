package org.example.vinetka_design

import org.springframework.data.jpa.repository.JpaRepository

interface VinetkaRepository : JpaRepository<Vinetka, Long>
interface UserRepository : JpaRepository<User, Long> {
    fun findByUsername(username: String): User?
}
interface ImageFileRepository : JpaRepository<ImageFile, String>