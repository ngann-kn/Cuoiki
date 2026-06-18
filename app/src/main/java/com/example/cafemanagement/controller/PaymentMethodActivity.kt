package com.example.cafemanagement.controller

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityPaymentMethodBinding

class PaymentMethodActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentMethodBinding

    // Phương thức hiện đang được chọn
    private var selectedMethod = ""

    // Mapping: tên phương thức → (row, checkmark, bgView, color)
    data class RowInfo(
        val row: LinearLayout,
        val check: TextView,
        val bg: View,
        val color: String,
        val key: String
    )

    private lateinit var rows: List<RowInfo>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentMethodBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Nhận phương thức đang được chọn từ CartActivity
        selectedMethod = intent.getStringExtra("CURRENT_METHOD") ?: ""

        rows = listOf(
            RowInfo(binding.rowCash,  binding.checkCash,  binding.bgCash,  "#4CAF50", "Tiền mặt"),
            RowInfo(binding.rowCard,  binding.checkCard,  binding.bgCard,  "#1E88E5", "Credit or debit card"),
            RowInfo(binding.rowBank,  binding.checkBank,  binding.bgBank,  "#FB8C00", "Chuyển khoản ngân hàng"),
            RowInfo(binding.rowZalo,  binding.checkZalo,  binding.bgZalo,  "#0068FF", "ZaloPay")
        )

        // Vẽ nền tròn cho từng icon
        rows.forEach { info ->
            info.bg.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(info.color))
            }
        }

        // Tái hiện trạng thái đã chọn (nếu có)
        if (selectedMethod.isNotEmpty()) {
            rows.find { it.key == selectedMethod }?.let { updateSelection(it) }
        }

        // Click mỗi row → chọn ngay và trả kết quả
        rows.forEach { info ->
            info.row.setOnClickListener {
                updateSelection(info)
                returnResult(info.key)
            }
        }
    }

    private fun updateSelection(selected: RowInfo) {
        rows.forEach { it.check.visibility = View.INVISIBLE }
        selected.check.visibility = View.VISIBLE
        selectedMethod = selected.key
    }

    private fun returnResult(method: String) {
        val result = Intent()
        result.putExtra("payment_method", method)
        setResult(RESULT_OK, result)
        finish()
    }
}
