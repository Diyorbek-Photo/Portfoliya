package org.example.vinetka_design

import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
import java.util.concurrent.TimeUnit

private val IMAGE_TYPES = mapOf(
    "jpg" to "image/jpeg",
    "jpeg" to "image/jpeg",
    "png" to "image/png",
    "webp" to "image/webp"
)

// Rasmlar bazada saqlanadi: hostingda disk qayta ishga tushganda tozalanadi, baza esa saqlanib qoladi
@RestController
class ImageController(private val repository: ImageFileRepository) {

    @PostMapping("/api/images")
    fun upload(@RequestParam("file") file: MultipartFile): Map<String, String> {
        val ext = (file.originalFilename ?: "").substringAfterLast('.', "").lowercase()
        val type = IMAGE_TYPES[ext]
            ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Faqat jpg, png yoki webp rasm yuklash mumkin")
        val name = "${UUID.randomUUID()}.$ext"
        repository.save(ImageFile(name = name, contentType = type, data = file.bytes))
        return mapOf("url" to "/uploads/$name")
    }

    @GetMapping("/uploads/{name}")
    fun get(@PathVariable name: String): ResponseEntity<ByteArray> {
        val image = repository.findById(name).orElse(null)
            ?: return ResponseEntity.notFound().build()
        // Nomi UUID, mazmuni o'zgarmaydi - brauzer uzoq keshlashi mumkin
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(image.contentType))
            .cacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic())
            .body(image.data)
    }
}
