package com.example.cafemanagement

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cafemanagement.controller.*
import com.example.cafemanagement.databinding.ActivityMainBinding
import com.example.cafemanagement.model.Category
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var currentTab = "CATEGORY"
    private var fullList = ArrayList<Category>()
    private lateinit var adapter: CategoryAdapter
    private lateinit var database: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance().getReference("Categories")

        setupBottomNavigation()
        loadCategoryData()

        binding.btnSignOut.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        binding.edtSearch.addTextChangedListener { text ->
            val query = text?.toString()?.trim()?.lowercase() ?: ""
            val filteredList = fullList.filter {
                it.name?.lowercase()?.contains(query) == true
            }
            adapter.updateList(filteredList)
        }
    }

    private fun setupBottomNavigation() {

        binding.tabCategory.setOnClickListener {
            switchTabStyle(binding.tvTabCategory, "Quản Lý Thể Loại", "Tìm kiếm thể loại...")
            currentTab = "CATEGORY"
            loadCategoryData()
        }

        binding.tabDrink.setOnClickListener {
            switchTabStyle(binding.tvTabDrink, "Quản Lý Đồ Uống", "Tìm kiếm đồ uống...")
            currentTab = "DRINK"
            startActivity(Intent(this, DrinkActivity::class.java))
        }

        binding.tabOrder.setOnClickListener {
            switchTabStyle(binding.tvTabOrder, "Quản Lý Đơn Hàng", "Tìm kiếm mã đơn...")
            currentTab = "ORDER"
            startActivity(Intent(this, OrderActivity::class.java))
        }

        binding.tabSettings.setOnClickListener {
            switchTabStyle(binding.tvTabSettings, "Cài Đặt Hệ Thống", "")
            currentTab = "SETTINGS"
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    private fun switchTabStyle(selectedTv: TextView, headerTitle: String, searchHint: String) {
        binding.tvTabCategory.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
        binding.tvTabDrink.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
        binding.tvTabOrder.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
        binding.tvTabSettings.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
        selectedTv.setTextColor(android.graphics.Color.parseColor("#3E2723"))
        binding.tvDashboardTitle.text = headerTitle
        binding.edtSearch.hint = searchHint
    }

    private fun loadCategoryData() {
        binding.rcvAdminContent.layoutManager = LinearLayoutManager(this)
        fullList = ArrayList()

        // Truyền đầy đủ onEditClick và onDeleteClick
        adapter = CategoryAdapter(
            fullList,
            onEditClick = { category ->
                // Mở CategoryActivity ở chế độ Sửa, truyền dữ liệu category sang
                val intent = Intent(this, CategoryActivity::class.java)
                intent.putExtra("EDIT_ID", category.id)
                intent.putExtra("EDIT_NAME", category.name)
                startActivity(intent)
            },
            onDeleteClick = { category ->
                // Xóa trực tiếp tại đây, có confirm dialog
                AlertDialog.Builder(this)
                    .setTitle("Xóa thể loại")
                    .setMessage("Bạn có chắc muốn xóa '${category.name}'?")
                    .setPositiveButton("Xóa") { _, _ ->
                        database.child(category.id ?: "").removeValue()
                            .addOnSuccessListener {
                                Toast.makeText(this, "Đã xóa!", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }
        )

        binding.rcvAdminContent.adapter = adapter

        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                fullList.clear()
                for (data in snapshot.children) {
                    val category = data.getValue(Category::class.java)
                    if (category != null) fullList.add(category)
                }
                adapter.notifyDataSetChanged()
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Lỗi kết nối database!", Toast.LENGTH_SHORT).show()
            }
        })

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, CategoryActivity::class.java))
        }
    }
}