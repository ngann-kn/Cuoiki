package com.example.cafemanagement.controller

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityAddToppingBinding
import com.example.cafemanagement.model.Topping
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class AddToppingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddToppingBinding
    private lateinit var database: DatabaseReference
    private var toppingEdit: Topping? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddToppingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance().getReference("Toppings")
        binding.btnBack.setOnClickListener { finish() }

        // Nhận dữ liệu truyền từ ToppingActivity sang bằng cách ép kiểu an toàn
        toppingEdit = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("TOPPING_EDIT", Topping::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("TOPPING_EDIT") as? Topping
        }

        // BIẾN ĐỔI GIAO DIỆN NẾU ĐANG Ở CHẾ ĐỘ SỬA
        if (toppingEdit != null) {
            binding.tvToppingToolbarTitle.text = "Sửa đồ uống đi kèm"
            binding.btnSubmitTopping.text = "CẬP NHẬT"

            // Đổ thông tin dữ liệu cũ lên các ô gõ chữ
            binding.edtToppingName.setText(toppingEdit!!.name)
            binding.edtToppingPrice.setText(toppingEdit!!.price.toLong().toString())
        }

        binding.btnSubmitTopping.setOnClickListener { saveToppingData() }
    }

    private fun saveToppingData() {
        val name = binding.edtToppingName.text?.toString()?.trim() ?: ""
        val priceStr = binding.edtToppingPrice.text?.toString()?.trim() ?: ""

        if (name.isEmpty() || priceStr.isEmpty()) {
            Toast.makeText(this, "Vui lòng điền đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
            return
        }

        val price = priceStr.toDoubleOrNull() ?: 0.0
        // Sửa thì dùng ID cũ, thêm mới thì tự sinh ID
        val toppingId = toppingEdit?.id ?: database.push().key ?: return
        val toppingData = Topping(toppingId, name, price)

        database.child(toppingId).setValue(toppingData).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Toast.makeText(this, "Lưu thông tin thành công!", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Lỗi kết nối Firebase!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}