package com.example.cafemanagement.controller

import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityAddDrinkBinding
import com.example.cafemanagement.model.Category
import com.example.cafemanagement.model.Drink
import com.google.firebase.database.*

class AddDrinkActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddDrinkBinding
    private lateinit var database: DatabaseReference
    private val categoryList = ArrayList<Category>()
    private val categoryNames = ArrayList<String>()
    private lateinit var spinnerAdapter: ArrayAdapter<String>
    private var drinkEdit: Drink? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddDrinkBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance().getReference("Drinks")
        binding.btnBack.setOnClickListener { finish() }

        spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categoryNames)
        binding.spnCategory.adapter = spinnerAdapter

        // Nhận dữ liệu cũ từ DrinkActivity truyền sang
        drinkEdit = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("DRINK_EDIT", Drink::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("DRINK_EDIT") as? Drink
        }

        // KIỂM TRA: NẾU LÀ SỬA THÌ THAY ĐỔI GIAO DIỆN VÀ ĐIỀN THÔNG TIN CŨ
        if (drinkEdit != null) {
            val drink = drinkEdit!!
            // 1. Đổi chữ tiêu đề
            binding.tvToolbarTitle.text = "Sửa đồ uống"
            binding.btnSubmit.text = "CẬP NHẬT"

            // 2. Điền dữ liệu cũ vào các ô nhập liệu
            binding.edtName.setText(drink.name)
            binding.edtDescription.setText(drink.description)
            binding.edtPrice.setText(drink.price.toLong().toString())
            binding.edtDiscount.setText(drink.discount.toString())
            binding.edtImageUrl.setText(drink.imageUrl)
        }

        loadCategoriesFromFirebase()
        binding.btnSubmit.setOnClickListener { saveDrinkData() }
    }

    private fun loadCategoriesFromFirebase() {
        FirebaseDatabase.getInstance().getReference("Categories").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                categoryList.clear()
                categoryNames.clear()
                var selectedIndex = 0

                for ((index, data) in snapshot.children.withIndex()) {
                    val cat = data.getValue(Category::class.java)
                    if (cat != null) {
                        categoryList.add(cat)
                        categoryNames.add(cat.name)
                        // Nếu là sửa, tìm đúng thể loại cũ để chọn sẵn
                        if (drinkEdit != null && cat.id == drinkEdit!!.categoryId) {
                            selectedIndex = index
                        }
                    }
                }
                spinnerAdapter.notifyDataSetChanged()
                binding.spnCategory.setSelection(selectedIndex)
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@AddDrinkActivity, "Lỗi tải thể loại", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun saveDrinkData() {
        val name = binding.edtName.text?.toString()?.trim() ?: ""
        val desc = binding.edtDescription.text?.toString()?.trim() ?: ""
        val priceStr = binding.edtPrice.text?.toString()?.trim() ?: ""
        val discountStr = binding.edtDiscount.text?.toString()?.trim() ?: ""
        val imageUrl = binding.edtImageUrl.text?.toString()?.trim() ?: ""

        if (name.isEmpty() || priceStr.isEmpty() || imageUrl.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đủ Tên, Giá và Link ảnh (*)", Toast.LENGTH_SHORT).show()
            return
        }

        val categoryId = if (categoryList.isNotEmpty()) categoryList[binding.spnCategory.selectedItemPosition].id else ""
        val price = priceStr.toDoubleOrNull() ?: 0.0
        val discount = discountStr.toIntOrNull() ?: 0

        // Nếu là Sửa thì giữ nguyên ID, nếu Thêm mới thì tạo ID trên Firebase
        val drinkId = drinkEdit?.id ?: database.push().key ?: return
        val newDrink = Drink(drinkId, name, price, categoryId, desc, discount, imageUrl)

        database.child(drinkId).setValue(newDrink).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Toast.makeText(this, if (drinkEdit != null) "Cập nhật thành công!" else "Thêm thành công!", Toast.LENGTH_SHORT).show()
                finish() // Cập nhật xong tự động đóng form
            } else {
                Toast.makeText(this, "Lỗi khi lưu dữ liệu", Toast.LENGTH_SHORT).show()
            }
        }
    }
}