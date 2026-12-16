package org.example.vinetka_design

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

@SpringBootApplication
class VinetkaDesignApplication

fun main(args: Array<String>) {
    applyDatabaseUrl()
    runApplication<VinetkaDesignApplication>(*args)
}

// .env faylidan bitta qiymatni o'qiydi (neon init yozgan "..." tirnoqlarni olib tashlaydi)
private fun readDotEnv(key: String): String? {
    val file = File(".env")
    if (!file.isFile) return null
    return file.readLines()
        .map { it.trim() }
        .firstOrNull { it.startsWith("$key=") }
        ?.substringAfter('=')
        ?.trim()
        ?.removeSurrounding("\"")
        ?.removeSurrounding("'")
}

// Hosting (Neon, Render va h.k.) beradigan postgresql://user:parol@host/db ko'rinishidagi
// DATABASE_URL ni Spring tushunadigan jdbc formatiga o'giradi.
// Avval tizim o'zgaruvchisi, keyin .env qaraladi. Ikkalasida ham bo'lmasa, application.yml ishlaydi.
private fun applyDatabaseUrl() {
    val raw = (System.getenv("DATABASE_URL") ?: readDotEnv("DATABASE_URL"))?.trim()
    if (raw.isNullOrEmpty() || !(raw.startsWith("postgres://") || raw.startsWith("postgresql://"))) return

    val uri = URI(raw)
    val decode = { s: String -> URLDecoder.decode(s, StandardCharsets.UTF_8) }
    val port = if (uri.port != -1) ":${uri.port}" else ""
    // channel_binding ni JDBC drayver tanimaydi, sslmode esa kerak
    val query = uri.rawQuery
        ?.split("&")
        ?.filterNot { it.startsWith("channel_binding=") }
        ?.joinToString("&")
    val jdbcUrl = "jdbc:postgresql://${uri.host}$port${uri.rawPath}" +
        if (query.isNullOrEmpty()) "" else "?$query"

    System.setProperty("spring.datasource.url", jdbcUrl)
    val userInfo = uri.rawUserInfo?.split(":", limit = 2) ?: emptyList()
    userInfo.getOrNull(0)?.let { System.setProperty("spring.datasource.username", decode(it)) }
    userInfo.getOrNull(1)?.let { System.setProperty("spring.datasource.password", decode(it)) }
}
