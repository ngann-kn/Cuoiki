package com.example.cafemanagement.model

import java.io.Serializable

data class Order(

    var id: String = "",

    var userId: String = "",

    var customerName: String = "Khách hàng",

    var customerPhone: String = "",

    var dateTime: String = "",

    var totalPrice: Double = 0.0,

    // 0: Nhận đơn
    // 1: Chuẩn bị
    // 2: Đang giao
    // 3: Hoàn thành
    var status: Int = 0,

    // Danh sách món tóm tắt
    var itemsSummary: String = "",

    // Địa chỉ giao hàng
    var address: String = "",

    // Ghi chú đơn hàng
    var note: String = "",

    // =========================
    // THÊM MỚI
    // =========================

    // Người nhận
    var receiverName: String = "",

    // SĐT người nhận
    var receiverPhone: String = "",

    // Voucher
    var voucherCode: String = "",

    // % giảm
    var discountPercent: Int = 0,

    // Phí ship
    var shippingFee: Double = 0.0,

    // Phương thức thanh toán
    var paymentMethod: String = "Tiền mặt"

) : Serializable