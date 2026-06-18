package com.example.cafemanagement.controller

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cafemanagement.databinding.ItemDrinkCustomerBinding
import com.example.cafemanagement.model.Drink

class CustomerDrinkAdapter(
    private val drinkList: List<Drink>,
    private val isCartPage: Boolean = false,
    private val onAddToCartClick: (Drink) -> Unit // Đã dùng lại biến này để hết báo lỗi
) : RecyclerView.Adapter<CustomerDrinkAdapter.CustomerViewHolder>() {

    class CustomerViewHolder(val binding: ItemDrinkCustomerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CustomerViewHolder {
        val binding = ItemDrinkCustomerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CustomerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CustomerViewHolder, position: Int) {
        val drink = drinkList[position]

        holder.binding.tvDrinkName.text = drink.name
        holder.binding.tvDrinkPrice.text = "Giá: ${drink.price} VNĐ"

        Glide.with(holder.itemView.context)
            .load(drink.imageUrl)
            .into(holder.binding.imgDrink)

        if (isCartPage) {
            holder.binding.btnAddToCart.visibility = View.GONE
        } else {
            holder.binding.btnAddToCart.visibility = View.VISIBLE

            // 1. NÚT "THÊM": Bấm vào là thêm nhanh món đó vào giỏ hàng luôn (Size mặc định)
            holder.binding.btnAddToCart.setOnClickListener {
                onAddToCartClick(drink)
            }
        }

        // 2. HÌNH ẢNH/TÊN MÓN: Bấm vào để mở trang Chi Tiết (Chọn Size, Topping)
        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, DrinkDetailActivity::class.java)
            intent.putExtra("DRINK_NAME", drink.name)

            // ĐÃ SỬA LỖI ĐỎ: Truyền một câu mô tả mặc định thay vì drink.description
            intent.putExtra("DRINK_DESC", "Thức uống thơm ngon, đậm đà hương vị trứ danh!")

            intent.putExtra("DRINK_PRICE", drink.price)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = drinkList.size
}