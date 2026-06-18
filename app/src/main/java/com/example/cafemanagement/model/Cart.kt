package com.example.cafemanagement.model

import java.io.Serializable

data class Cart(
    var id: String = "",
    var userId: String = "",
    var drinkId: String = "",
    var drinkName: String = "",
    var drinkPrice: Double = 0.0,
    var drinkImage: String = "",
    var quantity: Int = 1,

    var size: String = "Nhỏ",
    var sizePrice: Double = 0.0,

    var sugar: String = "100%",
    var ice: String = "100%",

    var toppings: String = "",
    var toppingPrice: Double = 0.0,

    var note: String = ""
) : Serializable