package com.example.cafemanagement.model

data class Address(
    var id: String = "",
    var userId: String = "",
    var fullName: String = "",
    var phone: String = "",
    var addressDetail: String = "",
    var isSelected: Boolean = false
)