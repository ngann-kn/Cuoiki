package com.example.cafemanagement.model

import java.io.Serializable

data class Voucher(
    var id: String = "",
    var code: String = "",           // Mã ưu đãi (VD: SUMMER26)
    var discount: Int = 0,           // Phần trăm giảm giá (VD: 15)
    var minOrder: Double = 0.0,      // Giá trị đơn tối thiểu (VD: 50000)
    var expiryDate: String = "",     // Ngày hết hạn (VD: 31/12/2026)
    var description: String = ""     // Mô tả (VD: Giảm 15% cho đơn từ 50k)
) : Serializable