package com.example.cafemanagement.controller

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cafemanagement.databinding.ItemDrinkBinding
import com.example.cafemanagement.model.Drink

class DrinkAdapter(
    private var list: List<Drink>,
    private var categoryMap: Map<String, String> = HashMap(), // Nhận bản đồ ID -> Tên từ Activity truyền qua
    private val onEditClick: (Drink) -> Unit,
    private val onDeleteClick: (Drink) -> Unit
) : RecyclerView.Adapter<DrinkAdapter.DrinkViewHolder>() {

    class DrinkViewHolder(val binding: ItemDrinkBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DrinkViewHolder {
        val binding = ItemDrinkBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DrinkViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DrinkViewHolder, position: Int) {
        val drink = list[position]

        // 1. Gán tên món
        holder.binding.tvDrinkName.text = drink.name

        // 2. Gán giá tiền trực tiếp dạng VNĐ
        holder.binding.tvDrinkPrice.text = "Giá: ${drink.price.toLong()} VNĐ"

        // 3. Tra cứu ID thể loại trong bản đồ đối chiếu để hiển thị chữ trực tiếp
        val categoryName = categoryMap[drink.categoryId] ?: "Chưa phân loại"
        holder.binding.tvDrinkCategory.text = "Thể loại: $categoryName"

        // 4. Load hình ảnh thời gian thực từ URL Firebase
        Glide.with(holder.itemView.context)
            .load(drink.imageUrl)
            .placeholder(android.R.drawable.ic_menu_report_image) // Ảnh hiển thị tạm thời
            .error(android.R.drawable.ic_menu_report_image)       // Ảnh báo nếu lỗi link rỗng
            .into(holder.binding.imgDrink)

        // Bắt sự kiện bấm nút chức năng
        holder.binding.btnEditDrink.setOnClickListener { onEditClick(drink) }
        holder.binding.btnDeleteDrink.setOnClickListener { onDeleteClick(drink) }
    }

    override fun getItemCount(): Int = list.size

    // Hàm cập nhật danh sách đồ uống kèm theo bản đồ phân loại mới
    fun updateList(newList: List<Drink>, newCategoryMap: Map<String, String> = this.categoryMap) {
        this.list = newList
        this.categoryMap = newCategoryMap
        notifyDataSetChanged()
    }
}