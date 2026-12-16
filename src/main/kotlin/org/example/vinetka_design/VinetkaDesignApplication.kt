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
    val fromEnv = System.getenv("DATABASE_URL")
    val source = if (fromEnv != null) "muhit o'zgaruvchisi" else ".env"
    val raw = normalizeDbUrl(fromEnv ?: readDotEnv("DATABASE_URL"))
    if (raw == null) {
        println("Baza: DATABASE_URL topilmadi, application.yml dagi DB_URL ishlatiladi")
        return
    }
    if (!(raw.startsWith("postgres://") || raw.startsWith("postgresql://"))) {
        println("Baza: XATO - DATABASE_URL ($source) postgresql:// bilan boshlanmaydi, e'tiborsiz qoldirildi")
        return
    }

    val uri = try {
        URI(raw)
    } catch (e: Exception) {
        println("Baza: XATO - DATABASE_URL ($source) ni o'qib bo'lmadi: ${e.javaClass.simpleName}")
        return
    }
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
    val user = userInfo.getOrNull(0)?.let(decode)
    val password = userInfo.getOrNull(1)?.let(decode)
    user?.let { System.setProperty("spring.datasource.username", it) }
    password?.let { System.setProperty("spring.datasource.password", it) }

    // Diagnostika: parolning o'zi hech qachon chiqarilmaydi
    println("Baza: DATABASE_URL ($source) -> host=${uri.host}, db=${uri.path.removePrefix("/")}, user=$user")
    when {
        password.isNullOrEmpty() ->
            println("Baza: OGOHLANTIRISH - DATABASE_URL ichida parol yo'q")
        password.all { it == '*' } ->
            println("Baza: OGOHLANTIRISH - parol yulduzchalar (****) bilan nusxalangan, haqiqiy parolni qo'ying")
    }
}

// Ko'p uchraydigan nusxalash xatolarini tuzatadi: psql '...' prefiksi va tirnoqlar
private fun normalizeDbUrl(value: String?): String? {
    var v = value?.trim() ?: return null
    if (v.startsWith("psql ")) v = v.removePrefix("psql ").trim()
    v = v.removeSurrounding("\"").removeSurrounding("'").trim()
    return v.ifEmpty { null }
}
