package com.example.cafemanagement.controller

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cafemanagement.databinding.ItemOrderBinding
import com.example.cafemanagement.model.Order
import com.google.firebase.database.*

class OrderAdapter(
    private var list: List<Order>,
    private val imageCache: HashMap<String, String>,
    private val onStatusUpdateClick: (Order) -> Unit,
    private val onTrackClick: (Order) -> Unit = {},
    private val onInvoiceClick: (Order) -> Unit = {}
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(val binding: ItemOrderBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = list[position]
        if (order.status == 3) {
            bindCompletedOrder(holder, order)
        } else {
            bindProcessingOrder(holder, order)
        }
    }

    private fun bindProcessingOrder(holder: OrderViewHolder, order: Order) {
        holder.binding.layoutProcessing.visibility = View.VISIBLE
        holder.binding.layoutCompleted.visibility = View.GONE
        holder.binding.layoutRating.visibility = View.GONE

        holder.binding.tvCustomerInfo.text = order.customerName.ifEmpty { order.userId }
        holder.binding.tvOrderId.text = order.id
        holder.binding.tvOrderItems.text = order.itemsSummary

        val totalFormatted = String.format("%,.0f", order.totalPrice)
            .replace(",", ".") + "vnd"
        holder.binding.tvOrderTotal.text = totalFormatted

        val drinkCount = order.itemsSummary.count { it == '●' }.takeIf { it > 0 } ?: 1
        holder.binding.tvOrderDate.text = "($drinkCount đồ uống)"

        holder.binding.btnTrackOrder.setOnClickListener { onTrackClick(order) }
    }

    private fun bindCompletedOrder(holder: OrderViewHolder, order: Order) {
        holder.binding.layoutProcessing.visibility = View.GONE
        holder.binding.layoutCompleted.visibility = View.VISIBLE

        holder.binding.tvCompletedCustomer.text = order.customerName.ifEmpty { order.userId }
        holder.binding.tvCompletedOrderId.text = order.id

        val itemNames = order.itemsSummary
            .split("\n")
            .filter { it.trim().startsWith("●") }
            .joinToString(", ") { line ->
                line.trim().removePrefix("●").trim()
                    .substringAfter("x ").substringBefore("(").trim()
            }
        holder.binding.tvCompletedItems.text = itemNames

        val totalFormatted = String.format("%,.0f", order.totalPrice)
            .replace(",", ".") + "vnd"
        holder.binding.tvCompletedTotal.text = totalFormatted

        val drinkCount = order.itemsSummary.count { it == '●' }.takeIf { it > 0 } ?: 1
        holder.binding.tvCompletedCount.text = "($drinkCount đồ uống)"

        // Reset ảnh về mặc định xám trước khi load
        Glide.with(holder.itemView.context).clear(holder.binding.imgCompletedDrink)
        val circleBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#E0E0E0"))
        }
        holder.binding.imgCompletedDrink.background = circleBg
        holder.binding.imgCompletedDrink.setImageDrawable(null)

        // Kiểm tra cache trước (nếu đã load lần trước)
        val cached = imageCache[order.id]
        if (!cached.isNullOrBlank() && !cached.startsWith("drinkId:")) {
            Glide.with(holder.itemView.context)
                .load(cached)
                .circleCrop()
                .into(holder.binding.imgCompletedDrink)
        } else {
            // Query thẳng cartItems từ Firebase — lấy drinkImage của item đầu tiên
            loadDrinkImageFromCartItems(order.id, holder)
        }

        holder.binding.btnViewInvoice.setOnClickListener { onInvoiceClick(order) }
        loadRating(order.id, holder)
    }

    /**
     * Lấy ảnh trực tiếp từ Orders/{orderId}/cartItems giống cách TrackOrderActivity làm,
     * ưu tiên drinkImage có sẵn, fallback sang Drinks/{drinkId}/imageUrl nếu trống.
     */
    private fun loadDrinkImageFromCartItems(orderId: String, holder: OrderViewHolder) {
        FirebaseDatabase.getInstance()
            .getReference("Orders")
            .child(orderId)
            .child("cartItems")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    // Lấy item đầu tiên trong cartItems
                    val firstItem = snapshot.children.firstOrNull() ?: return

                    val drinkImage = firstItem.child("drinkImage")
                        .getValue(String::class.java) ?: ""
                    val drinkId = firstItem.child("drinkId")
                        .getValue(String::class.java) ?: ""

                    when {
                        drinkImage.isNotBlank() -> {
                            // Có URL thẳng → load luôn và lưu cache
                            imageCache[orderId] = drinkImage
                            Glide.with(holder.itemView.context)
                                .load(drinkImage)
                                .circleCrop()
                                .into(holder.binding.imgCompletedDrink)
                        }
                        drinkId.isNotBlank() -> {
                            // drinkImage trống → fallback lấy từ Drinks node
                            FirebaseDatabase.getInstance()
                                .getReference("Drinks")
                                .child(drinkId)
                                .child("imageUrl")
                                .addListenerForSingleValueEvent(object : ValueEventListener {
                                    override fun onDataChange(snap: DataSnapshot) {
                                        val url = snap.getValue(String::class.java) ?: ""
                                        if (url.isNotBlank()) {
                                            imageCache[orderId] = url
                                            Glide.with(holder.itemView.context)
                                                .load(url)
                                                .circleCrop()
                                                .into(holder.binding.imgCompletedDrink)
                                        }
                                    }
                                    override fun onCancelled(e: DatabaseError) {}
                                })
                        }
                    }
                }
                override fun onCancelled(e: DatabaseError) {}
            })
    }

    private fun loadRating(orderId: String, holder: OrderViewHolder) {
        holder.binding.layoutRating.visibility = View.GONE
        FirebaseDatabase.getInstance().getReference("Feedbacks")
            .orderByChild("orderId")
            .equalTo(orderId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) return
                    val data = snapshot.children.firstOrNull() ?: return
                    val rating = data.child("rating").getValue(Float::class.java) ?: 0f
                    val comment = data.child("comment").getValue(String::class.java) ?: ""
                    if (rating > 0) {
                        holder.binding.tvRatingScore.text = String.format("%.1f ⭐", rating)
                        holder.binding.tvRatingComment.text = comment
                        holder.binding.layoutRating.visibility = View.VISIBLE
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    override fun getItemCount(): Int = list.size

    fun updateList(newList: List<Order>) {
        this.list = newList
        notifyDataSetChanged()
    }
}