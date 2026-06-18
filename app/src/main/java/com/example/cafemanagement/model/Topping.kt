package com.example.cafemanagement.model

import java.io.Serializable

data class Topping(
    var id: String = "",
    var name: String = "",
    var price: Double = 0.0
) : Serializable