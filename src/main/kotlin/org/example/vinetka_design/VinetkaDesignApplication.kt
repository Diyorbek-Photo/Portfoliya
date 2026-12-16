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
    logEnvNames()
    applyAdminPassword()
    applyDatabaseUrl()
    runApplication<VinetkaDesignApplication>(*args)
}

// Kirillcha harflar lotinchasiga o'xshaydi (А/A, Е/E, Т/T ...) - nomda adashib qolsa ham topamiz
private val LOOKALIKES = mapOf(
    'А' to 'A', 'В' to 'B', 'Е' to 'E', 'К' to 'K', 'М' to 'M', 'Н' to 'H', 'О' to 'O',
    'Р' to 'P', 'С' to 'C', 'Т' to 'T', 'Х' to 'X', 'У' to 'Y',
    'а' to 'A', 'в' to 'B', 'е' to 'E', 'к' to 'K', 'м' to 'M', 'н' to 'H', 'о' to 'O',
    'р' to 'P', 'с' to 'C', 'т' to 'T', 'х' to 'X', 'у' to 'Y'
)

private fun normKey(key: String): String =
    key.trim().map { LOOKALIKES[it] ?: it }.joinToString("").uppercase().replace(' ', '_').replace('-', '_')

// Avval aniq nom bilan, keyin "o'xshash" nom bilan qidiradi
private fun findEnv(name: String): Pair<String, String>? {
    System.getenv(name)?.let { return name to it }
    return System.getenv().entries.firstOrNull { normKey(it.key) == name }?.let { it.key to it.value }
}

// Diagnostika: faqat NOMLAR chiqariladi, qiymatlar hech qachon
private fun logEnvNames() {
    val system = setOf("PATH", "HOME", "HOSTNAME", "LANG", "TERM", "PWD", "SHLVL", "JAVA_HOME", "JAVA_VERSION", "JAVA_TOOL_OPTIONS", "_")
    val names = System.getenv().keys.filter { it !in system && !it.startsWith("RENDER") }.sorted()
    println("Muhit: o'zgaruvchilar nomlari = $names")
}

private fun applyAdminPassword() {
    val found = findEnv("ADMIN_PASSWORD")
    when {
        found == null -> if (readDotEnv("ADMIN_PASSWORD") == null) println("Admin: XATO - ADMIN_PASSWORD topilmadi")
        found.first != "ADMIN_PASSWORD" -> {
            System.setProperty("ADMIN_PASSWORD", found.second)
            println("Admin: ADMIN_PASSWORD '${found.first}' nomi ostidan olindi (nomda kirillcha harf yoki bo'shliq bor)")
        }
    }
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
    // 1) DATABASE_URL (yoki o'xshash nom), 2) qiymati postgresql:// bo'lgan istalgan o'zgaruvchi, 3) .env
    val found = findEnv("DATABASE_URL")
        ?: System.getenv().entries
            .firstOrNull { e -> normalizeDbUrl(e.value)?.let { it.startsWith("postgres://") || it.startsWith("postgresql://") } == true }
            ?.let { it.key to it.value }
    val fromEnv = found?.second
    val source = if (found != null) "muhit o'zgaruvchisi '${found.first}'" else ".env"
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
