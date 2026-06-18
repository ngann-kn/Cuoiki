package com.example.cafemanagement.controller

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cafemanagement.databinding.ActivityCategoryBinding
import com.example.cafemanagement.model.Category
import com.google.firebase.database.*

class CategoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCategoryBinding
    private lateinit var database: DatabaseReference
    private lateinit var categoryList: MutableList<Category>
    private lateinit var adapter: CategoryAdapter

    private var isEditing = false
    private var editingCategoryId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        database = FirebaseDatabase.getInstance().getReference("Categories")
        categoryList = mutableListOf()
        binding.rvCategories.layoutManager = LinearLayoutManager(this)

        adapter = CategoryAdapter(
            categoryList,
            onEditClick = { category -> setupEditMode(category) },
            onDeleteClick = { category -> deleteCategory(category) }
        )
        binding.rvCategories.adapter = adapter

        loadCategories()

        // Nhận dữ liệu từ MainActivity nếu bấm nút Sửa từ danh sách
        val editId = intent.getStringExtra("EDIT_ID")
        val editName = intent.getStringExtra("EDIT_NAME")
        if (!editId.isNullOrEmpty() && !editName.isNullOrEmpty()) {
            isEditing = true
            editingCategoryId = editId
            binding.edtCategoryName.setText(editName)
            binding.btnAddCategory.text = "CẬP NHẬT"
        }

        binding.btnAddCategory.setOnClickListener {
            val categoryName = binding.edtCategoryName.text.toString().trim()
            if (categoryName.isNotEmpty()) {
                if (isEditing) {
                    updateCategoryInFirebase(editingCategoryId, categoryName)
                } else {
                    addCategoryToFirebase(categoryName)
                }
            } else {
                Toast.makeText(this, "Vui lòng nhập tên thể loại!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadCategories() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                categoryList.clear()
                for (data in snapshot.children) {
                    val category = data.getValue(Category::class.java)
                    if (category != null) categoryList.add(category)
                }
                adapter.notifyDataSetChanged()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun addCategoryToFirebase(name: String) {
        val categoryId = database.push().key
        if (categoryId != null) {
            val category = Category(categoryId, name)
            database.child(categoryId).setValue(category)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "Thêm thành công!", Toast.LENGTH_SHORT).show()
                        resetForm()
                    }
                }
        }
    }

    private fun setupEditMode(category: Category) {
        isEditing = true
        editingCategoryId = category.id ?: ""
        binding.edtCategoryName.setText(category.name)
        binding.btnAddCategory.text = "CẬP NHẬT"
    }

    private fun updateCategoryInFirebase(id: String, newName: String) {
        val updatedCategory = Category(id, newName)
        database.child(id).setValue(updatedCategory)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Cập nhật thành công!", Toast.LENGTH_SHORT).show()
                    resetForm()
                    finish()
                }
            }
    }

    private fun deleteCategory(category: Category) {
        AlertDialog.Builder(this)
            .setTitle("Xóa thể loại")
            .setMessage("Bạn có chắc muốn xóa '${category.name}'?")
            .setPositiveButton("Xóa") { _, _ ->
                database.child(category.id ?: "").removeValue().addOnSuccessListener {
                    Toast.makeText(this, "Đã xóa!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun resetForm() {
        binding.edtCategoryName.text.clear()
        isEditing = false
        editingCategoryId = ""
        binding.btnAddCategory.text = "THÊM"
    }
}