package org.example.vinetka_design

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.nio.file.Files
import java.nio.file.Paths
import java.util.UUID

@RestController
@RequestMapping("/api/images")
class ImageController(
    @Value("\${app.upload-dir:uploads}") private val uploadDir: String
) {

    @PostMapping
    fun upload(@RequestParam("file") file: MultipartFile): Map<String, String> {
        val ext = (file.originalFilename ?: "").substringAfterLast('.', "").lowercase()
        if (ext !in listOf("jpg", "jpeg", "png", "webp")) {
            throw RuntimeException("Faqat jpg, png yoki webp rasm yuklash mumkin")
        }
        val dir = Paths.get(uploadDir).toAbsolutePath()
        Files.createDirectories(dir)
        val name = "${UUID.randomUUID()}.$ext"
        file.inputStream.use { Files.copy(it, dir.resolve(name)) }
        return mapOf("url" to "/uploads/$name")
    }
}

@Configuration
class WebConfig(
    @Value("\${app.upload-dir:uploads}") private val uploadDir: String
) : WebMvcConfigurer {

    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        val dir = Paths.get(uploadDir).toAbsolutePath()
        Files.createDirectories(dir)
        registry.addResourceHandler("/uploads/**")
            .addResourceLocations("file:$dir/")
    }
}