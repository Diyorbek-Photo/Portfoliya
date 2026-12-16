package org.example.vinetka_design

import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service

@Service
class VinetkaService(private val repository: VinetkaRepository) {

    fun getAll(): List<Vinetka> = repository.findAll(Sort.by("id"))

    fun create(vinetka: Vinetka): Vinetka {
        vinetka.id = null
        return repository.save(vinetka)
    }

    fun update(id: Long, data: Vinetka): Vinetka {
        val v = repository.findById(id)
            .orElseThrow { RuntimeException("Vinetka topilmadi: $id") }
        v.name = data.name
        v.description = data.description
        v.imageUrl = data.imageUrl
        v.telegramUrl = data.telegramUrl
        return repository.save(v)
    }

    fun delete(id: Long) = repository.deleteById(id)
}