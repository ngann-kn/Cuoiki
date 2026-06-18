package com.example.cafemanagement.controller

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.cafemanagement.databinding.ItemCategoryBinding
import com.example.cafemanagement.model.Category

class CategoryAdapter(
    private var list: List<Category>, // 1. Đổi 'val' thành 'var' để có thể cập nhật khi tìm kiếm
    private val onEditClick: ((Category) -> Unit)? = null,   // 2. Thêm '? = null' để biến nó thành tùy chọn
    private val onDeleteClick: ((Category) -> Unit)? = null  //    để MainActivity không bị báo lỗi đỏ
) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

    class CategoryViewHolder(val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = list[position]
        holder.binding.tvCategoryName.text = category.name

        // Bắt sự kiện bấm nút (chỉ gọi khi có truyền hàm Sửa/Xóa vào)
        holder.binding.btnEditCategory.setOnClickListener { onEditClick?.invoke(category) }
        holder.binding.btnDeleteCategory.setOnClickListener { onDeleteClick?.invoke(category) }
    }

    override fun getItemCount(): Int = list.size

    // 3. Hàm phục vụ cho thanh Tìm Kiếm (Search) ở MainActivity
    fun updateList(newList: List<Category>) {
        this.list = newList
        notifyDataSetChanged()
    }
}