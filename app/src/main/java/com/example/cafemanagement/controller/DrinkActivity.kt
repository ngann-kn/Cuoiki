package com.example.cafemanagement.controller

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cafemanagement.databinding.ActivityDrinkBinding
import com.example.cafemanagement.model.Category
import com.example.cafemanagement.model.Drink
import com.google.firebase.database.*

class DrinkActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDrinkBinding
    private lateinit var database: DatabaseReference
    private var fullDrinkList = ArrayList<Drink>()
    private var categoryMap = HashMap<String, String>() // Bản đồ Key-Value thông minh
    private lateinit var adapter: DrinkAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDrinkBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        database = FirebaseDatabase.getInstance().getReference("Drinks")

        // Khởi tạo Adapter liên kết danh sách và bản đồ thể loại
        binding.rvDrinks.layoutManager = LinearLayoutManager(this)
        adapter = DrinkAdapter(fullDrinkList, categoryMap,
            onEditClick = { drink ->
                val intent = Intent(this, AddDrinkActivity::class.java)
                intent.putExtra("DRINK_EDIT", drink)
                startActivity(intent)
            },
            onDeleteClick = { drink -> deleteDrink(drink) }
        )
        binding.rvDrinks.adapter = adapter

        // Tiến hành nạp liên hoàn Thể Loại -> Đồ Uống
        loadCategoriesThenDrinks()

        // Xử lý bộ lọc tìm kiếm đồ uống mượt mà thời gian thực
        binding.edtSearchDrink.addTextChangedListener { text ->
            val query = text?.toString()?.trim()?.lowercase() ?: ""
            val filteredList = fullDrinkList.filter {
                it.name.lowercase().contains(query)
            }
            adapter.updateList(filteredList, categoryMap)
        }

        binding.fabAddDrink.setOnClickListener {
            val intent = Intent(this, AddDrinkActivity::class.java)
            startActivity(intent)
        }
    }

    // Hàm chịu trách nhiệm nạp dữ liệu bảng Categories trước để sẵn sàng ánh xạ tên gọi
    private fun loadCategoriesThenDrinks() {
        val catRef = FirebaseDatabase.getInstance().getReference("Categories")
        catRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(catSnapshot: DataSnapshot) {
                categoryMap.clear()
                for (data in catSnapshot.children) {
                    val cat = data.getValue(Category::class.java)
                    if (cat != null) {
                        categoryMap[cat.id] = cat.name
                    }
                }
                // Đồng bộ nạp tiếp bảng đồ uống ngay sau khi chuẩn bị xong Map dữ liệu
                loadDrinksFromFirebase()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@DrinkActivity, "Lỗi nạp danh mục!", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun loadDrinksFromFirebase() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                fullDrinkList.clear()
                for (data in snapshot.children) {
                    val drink = data.getValue(Drink::class.java)
                    if (drink != null) {
                        fullDrinkList.add(drink)
                    }
                }
                // Đổ đồng bộ cả 2 nguồn dữ liệu giúp giao diện bừng sáng đầy đủ thông tin
                adapter.updateList(fullDrinkList, categoryMap)
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@DrinkActivity, "Lỗi nạp đồ uống!", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun deleteDrink(drink: Drink) {
        AlertDialog.Builder(this)
            .setTitle("Xóa đồ uống")
            .setMessage("Bạn có chắc chắn muốn xóa món '${drink.name}' không?")
            .setPositiveButton("Xóa") { _, _ ->
                database.child(drink.id).removeValue().addOnSuccessListener {
                    Toast.makeText(this, "Đã xóa thành công!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}