package com.example.cafemanagement.controller

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cafemanagement.databinding.ItemCartBinding
import com.example.cafemanagement.model.Cart

class CartAdapter(
    private var list: List<Cart>,
    private val onIncrease: (Cart) -> Unit,
    private val onDecrease: (Cart) -> Unit,
    private val onDelete: (Cart) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    inner class CartViewHolder(
        val binding: ItemCartBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CartViewHolder {

        return CartViewHolder(
            ItemCartBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(
        holder: CartViewHolder,
        position: Int
    ) {

        val cart = list[position]

        holder.binding.tvCartName.text =
            cart.drinkName

        var optionText =
            "Đồ uống ${cart.size}, " +
                    "Đường ${cart.sugar}, " +
                    "Đá ${cart.ice}"

        if (cart.toppings.isNotEmpty()) {
            optionText += "\nTopping: ${cart.toppings}"
        }

        holder.binding.tvCartOptions.text =
            optionText

        if (cart.note.isNotEmpty()) {

            holder.binding.tvCartNote.visibility =
                View.VISIBLE

            holder.binding.tvCartNote.text =
                "Ghi chú: ${cart.note}"

        } else {

            holder.binding.tvCartNote.visibility =
                View.GONE
        }

        val unitPrice =
            cart.drinkPrice +
                    cart.sizePrice +
                    cart.toppingPrice

        val totalItemPrice =
            unitPrice * cart.quantity

        holder.binding.tvCartPrice.text =
            "${totalItemPrice.toLong()}đ"

        holder.binding.tvCartQuantity.text =
            cart.quantity.toString()

        Glide.with(holder.itemView.context)
            .load(cart.drinkImage)
            .into(holder.binding.imgCartDrink)

        holder.binding.btnCartPlus.setOnClickListener {
            onIncrease(cart)
        }

        holder.binding.btnCartMinus.setOnClickListener {
            onDecrease(cart)
        }

        holder.binding.btnDelete.setOnClickListener {
            onDelete(cart)
        }
    }

    override fun getItemCount(): Int {
        return list.size
    }

    fun updateData(newList: List<Cart>) {
        list = newList
        notifyDataSetChanged()
    }
}