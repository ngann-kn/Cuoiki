package com.example.cafemanagement.model

import java.io.Serializable

data class Drink(

    var id: String = "",

    var name: String = "",

    var price: Double = 0.0,

    var categoryId: String = "",

    var description: String = "",

    var discount: Int = 0,

    var imageUrl: String = ""

) : Serializable