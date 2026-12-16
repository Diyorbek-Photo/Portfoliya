package org.example.vinetka_design

import jakarta.persistence.*

@Entity
@Table(name = "vinetkas")
class Vinetka(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false)
    var name: String = "",

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    var imageUrl: String? = null,

    var telegramUrl: String? = null
)
@Entity
@Table(name = "users")
class User(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false, unique = true)
    var username: String = "",

    @Column(nullable = false)
    var password: String = ""
)

@Entity
@Table(name = "images")
class ImageFile(
    @Id
    var name: String = "",

    @Column(nullable = false)
    var contentType: String = "",

    @Column(nullable = false, columnDefinition = "bytea")
    var data: ByteArray = ByteArray(0)
)