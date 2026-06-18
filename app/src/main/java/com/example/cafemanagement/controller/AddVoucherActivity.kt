package com.example.cafemanagement.controller

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityAddVoucherBinding
import com.example.cafemanagement.model.Voucher
import com.google.firebase.database.FirebaseDatabase

class AddVoucherActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddVoucherBinding
    private var voucherEdit: Voucher? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddVoucherBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Nhận dữ liệu nếu là chế độ Sửa
        voucherEdit = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("VOUCHER_EDIT", Voucher::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("VOUCHER_EDIT") as? Voucher
        }

        if (voucherEdit != null) {
            binding.tvToolbarTitle.text = "Sửa khuyến mại"
            binding.btnSubmit.text = "CẬP NHẬT"
            binding.edtDiscount.setText(voucherEdit!!.discount.toString())
            binding.edtMinOrder.setText(voucherEdit!!.minOrder.toLong().toString())
        }

        binding.btnSubmit.setOnClickListener { saveVoucherData() }
    }

    private fun saveVoucherData() {
        val discountStr = binding.edtDiscount.text?.toString()?.trim() ?: ""
        val minOrderStr = binding.edtMinOrder.text?.toString()?.trim() ?: ""

        if (discountStr.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập phần trăm giảm giá!", Toast.LENGTH_SHORT).show()
            return
        }

        val discount = discountStr.toIntOrNull() ?: 0
        if (discount <= 0 || discount > 100) {
            Toast.makeText(this, "Giảm giá phải từ 1 đến 100!", Toast.LENGTH_SHORT).show()
            return
        }

        val minOrder = minOrderStr.toDoubleOrNull() ?: 0.0

        // Tự động tạo mô tả theo đúng ảnh 2: "Giảm giá X%" + "Áp dụng cho đơn hàng tối thiểu Y vnd"
        val desc = if (minOrder > 0)
            "Áp dụng cho đơn hàng tối thiểu ${minOrder.toLong()}vnd"
        else
            "Áp dụng cho mọi đơn hàng"

        val database = FirebaseDatabase.getInstance().getReference("Vouchers")
        val voucherId = voucherEdit?.id ?: database.push().key ?: return

        val newVoucher = Voucher(
            id = voucherId,
            code = "SALE$discount",
            discount = discount,
            minOrder = minOrder,
            expiryDate = "",
            description = desc
        )

        database.child(voucherId).setValue(newVoucher).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Toast.makeText(this, "Lưu thành công!", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Lỗi kết nối Firebase!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}