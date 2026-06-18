package com.example.cafemanagement.model

data class User(

    var id: String? = "",

    var fullName: String? = "",

    var email: String? = "",

    var role: String? = "User"

) {
    constructor() : this("", "", "", "User")
}