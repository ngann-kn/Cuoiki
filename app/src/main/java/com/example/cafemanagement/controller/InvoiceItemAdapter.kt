package com.example.cafemanagement.controller

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cafemanagement.R
import com.example.cafemanagement.databinding.ItemInvoiceProductBinding
import com.example.cafemanagement.model.Cart
import java.util.Locale

class InvoiceItemAdapter(
    private val items: List<Cart>
) : RecyclerView.Adapter<InvoiceItemAdapter.InvoiceViewHolder>() {

    inner class InvoiceViewHolder(
        val binding: ItemInvoiceProductBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): InvoiceViewHolder {

        return InvoiceViewHolder(
            ItemInvoiceProductBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(
        holder: InvoiceViewHolder,
        position: Int
    ) {

        try {

            val cart = items[position]

            // ===== Tên sản phẩm =====
            holder.binding.tvInvoiceDrinkName.text =
                cart.drinkName

            // ===== Options =====
            val optionParts = mutableListOf<String>()

            if (cart.ice.isNotBlank()) {
                optionParts.add("Đá: ${cart.ice}")
            }

            if (cart.size.isNotBlank()) {
                optionParts.add("Size: ${cart.size}")
            }

            if (cart.sugar.isNotBlank()) {
                optionParts.add("Đường: ${cart.sugar}")
            }

            if (cart.toppings.isNotBlank()) {
                optionParts.add("Topping: ${cart.toppings}")
            }

            holder.binding.tvInvoiceDrinkOptions.text =
                optionParts.joinToString(", ")

            // ===== Giá =====
            val unitPrice =
                cart.drinkPrice +
                        cart.sizePrice +
                        cart.toppingPrice

            val lineTotal =
                unitPrice * cart.quantity

            holder.binding.tvInvoiceDrinkPrice.text =
                formatVnd(lineTotal)

            // ===== Số lượng =====
            holder.binding.tvInvoiceDrinkQty.text =
                "x${cart.quantity}"

            // ===== Hình ảnh =====
            if (cart.drinkImage.isNotBlank()) {

                Glide.with(holder.itemView.context)
                    .load(cart.drinkImage)
                    .circleCrop()
                    .placeholder(R.drawable.ic_launcher_background)
                    .error(R.drawable.ic_launcher_background)
                    .into(holder.binding.imgInvoiceDrink)

            } else {

                holder.binding.imgInvoiceDrink
                    .setImageResource(R.drawable.ic_launcher_background)
            }

        } catch (e: Exception) {

            e.printStackTrace()
        }
    }

    override fun getItemCount(): Int {

        return items.size
    }

    // ===== Format VNĐ =====
    private fun formatVnd(price: Double): String {

        return String.format(
            Locale.getDefault(),
            "%,.0f",
            price
        ).replace(",", ".") + " VNĐ"
    }
}