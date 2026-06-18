package com.example.cafemanagement.controller

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cafemanagement.R
import com.example.cafemanagement.databinding.ActivityTrackOrderBinding
import com.example.cafemanagement.databinding.ItemTrackDrinkBinding
import com.example.cafemanagement.model.Cart
import com.example.cafemanagement.model.Order
import com.google.firebase.database.*

class TrackOrderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTrackOrderBinding
    private var order: Order? = null
    private var cartItems = ArrayList<Cart>()
    private var isAdmin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrackOrderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isAdmin = intent.getBooleanExtra("IS_ADMIN", false)

        order = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("ORDER", Order::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("ORDER") as? Order
        }

        @Suppress("UNCHECKED_CAST", "DEPRECATION")
        val passed = intent.getSerializableExtra("CART_LIST") as? ArrayList<Cart>
        if (passed != null) cartItems = passed

        val orderId = intent.getStringExtra("ORDER_ID") ?: order?.id ?: ""

        binding.btnBack.setOnClickListener { finish() }
        binding.rvTrackItems.layoutManager = LinearLayoutManager(this)

        // Admin: ẩn bottomLayout ngay từ đầu
        if (isAdmin) binding.bottomLayout.visibility = View.GONE

        if (orderId.isNotEmpty()) {
            loadOrderRealtime(orderId)
        } else if (order != null) {
            enrichImagesAndBind(order!!)
        }
    }

    private fun loadOrderRealtime(orderId: String) {
        FirebaseDatabase.getInstance()
            .getReference("Orders")
            .child(orderId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val o = Order()
                    o.id = snapshot.child("id").getValue(String::class.java) ?: orderId
                    o.userId = snapshot.child("userId").getValue(String::class.java) ?: ""
                    o.customerName = snapshot.child("customerName").getValue(String::class.java) ?: ""
                    o.itemsSummary = snapshot.child("itemsSummary").getValue(String::class.java) ?: ""
                    o.totalPrice = snapshot.child("totalPrice").getValue(Double::class.java) ?: 0.0
                    o.dateTime = snapshot.child("dateTime").getValue(String::class.java) ?: ""
                    o.paymentMethod = snapshot.child("paymentMethod").getValue(String::class.java) ?: ""
                    o.discountPercent = snapshot.child("discountPercent").getValue(Int::class.java) ?: 0

                    val statusRaw = snapshot.child("status").value
                    o.status = when (statusRaw) {
                        is Long -> statusRaw.toInt()
                        is Int -> statusRaw
                        is String -> statusRaw.toIntOrNull() ?: 0
                        else -> 0
                    }

                    // Đọc cartItems — thử getValue trước, fallback thủ công
                    cartItems.clear()
                    for (itemSnap in snapshot.child("cartItems").children) {
                        val cartAuto = try {
                            itemSnap.getValue(Cart::class.java)
                        } catch (e: Exception) { null }

                        if (cartAuto != null && cartAuto.drinkName.isNotEmpty()) {
                            cartItems.add(cartAuto)
                            continue
                        }
                        // Đọc thủ công
                        try {
                            val cart = Cart(
                                id = itemSnap.child("id").getValue(String::class.java) ?: "",
                                userId = itemSnap.child("userId").getValue(String::class.java) ?: "",
                                drinkId = itemSnap.child("drinkId").getValue(String::class.java) ?: "",
                                drinkName = itemSnap.child("drinkName").getValue(String::class.java) ?: "",
                                drinkPrice = itemSnap.child("drinkPrice").getValue(Double::class.java) ?: 0.0,
                                drinkImage = itemSnap.child("drinkImage").getValue(String::class.java) ?: "",
                                quantity = (itemSnap.child("quantity").getValue(Long::class.java) ?: 1L).toInt(),
                                size = itemSnap.child("size").getValue(String::class.java) ?: "",
                                sizePrice = itemSnap.child("sizePrice").getValue(Double::class.java) ?: 0.0,
                                sugar = itemSnap.child("sugar").getValue(String::class.java) ?: "",
                                ice = itemSnap.child("ice").getValue(String::class.java) ?: "",
                                toppings = itemSnap.child("toppings").getValue(String::class.java) ?: "",
                                toppingPrice = itemSnap.child("toppingPrice").getValue(Double::class.java) ?: 0.0,
                                note = itemSnap.child("note").getValue(String::class.java) ?: ""
                            )
                            if (cart.drinkName.isNotEmpty()) cartItems.add(cart)
                        } catch (e: Exception) { e.printStackTrace() }
                    }

                    order = o

                    // KEY FIX: Nếu drinkImage trống → fetch từ Firebase Drinks node
                    enrichImagesAndBind(o)
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    /**
     * Với mỗi cart item thiếu drinkImage nhưng có drinkId,
     * tự động lấy imageUrl từ Firebase Drinks/{drinkId}/imageUrl
     * rồi mới gọi bindOrder — giải quyết triệt để ảnh không hiển thị
     */
    private fun enrichImagesAndBind(o: Order) {
        val itemsNeedImage = cartItems.filter {
            it.drinkImage.isEmpty() && it.drinkId.isNotEmpty()
        }

        if (itemsNeedImage.isEmpty()) {
            // Tất cả đã có ảnh hoặc không có cartItems → bind luôn
            bindOrder(o)
            return
        }

        var pendingCount = itemsNeedImage.size

        for (cartItem in itemsNeedImage) {
            FirebaseDatabase.getInstance()
                .getReference("Drinks")
                .child(cartItem.drinkId)
                .child("imageUrl")
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        cartItem.drinkImage = snapshot.getValue(String::class.java) ?: ""
                        pendingCount--
                        if (pendingCount == 0) bindOrder(o)
                    }
                    override fun onCancelled(error: DatabaseError) {
                        pendingCount--
                        if (pendingCount == 0) bindOrder(o)
                    }
                })
        }
    }

    private fun bindOrder(o: Order) {
        if (cartItems.isNotEmpty()) {
            binding.rvTrackItems.adapter = CartItemAdapter(cartItems)
        } else {
            binding.rvTrackItems.adapter = ParsedItemAdapter(parseItemsSummary(o.itemsSummary))
        }

        binding.layoutInvoiceLink.setOnClickListener {
            val intent = Intent(this, InvoiceActivity::class.java)
            intent.putExtra("ORDER", o)
            intent.putExtra("SUBTOTAL", o.totalPrice)
            intent.putExtra("DISCOUNT", o.totalPrice * o.discountPercent / 100.0)
            intent.putExtra("TRANSACTION_ID", System.currentTimeMillis())
            if (cartItems.isNotEmpty()) intent.putExtra("CART_LIST", cartItems)
            startActivity(intent)
        }

        updateTrackingUI(o.status)

        if (isAdmin) {
            binding.bottomLayout.visibility = View.GONE

            binding.layoutStep2.setOnClickListener {
                if (o.status < 1) updateStatus(o.id, 1, "Đã xác nhận chuẩn bị đơn hàng!")
            }
            binding.layoutStep3.setOnClickListener {
                when {
                    o.status == 1 -> updateStatus(o.id, 2, "Đã xác nhận giao hàng!")
                    o.status == 2 -> updateStatus(o.id, 3, "Đơn hàng đã hoàn thành!")
                    else -> Toast.makeText(this, "Đơn hàng đã hoàn thành", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            if (o.status == 3) {
                binding.bottomLayout.visibility = View.GONE
            } else {
                binding.bottomLayout.visibility = View.VISIBLE
                val canReceive = o.status == 2
                binding.btnReceiveOrder.isEnabled = canReceive
                binding.tvReceiveNote.visibility = View.VISIBLE
                if (canReceive) {
                    binding.btnReceiveOrder.backgroundTintList =
                        android.content.res.ColorStateList.valueOf(Color.parseColor("#3E2723"))
                    binding.btnReceiveOrder.setTextColor(Color.WHITE)
                    binding.btnReceiveOrder.setOnClickListener {
                        FirebaseDatabase.getInstance().getReference("Orders")
                            .child(o.id).child("status").setValue(3)
                            .addOnSuccessListener {
                                val intent = Intent(this, RatingActivity::class.java)
                                intent.putExtra("MODE", "delivery")
                                intent.putExtra("ORDER_ID", o.id)
                                startActivity(intent)
                                finish()
                            }
                    }
                } else {
                    binding.btnReceiveOrder.backgroundTintList =
                        android.content.res.ColorStateList.valueOf(Color.parseColor("#BDBDBD"))
                    binding.btnReceiveOrder.setTextColor(Color.parseColor("#757575"))
                }
            }
        }
    }

    private fun updateStatus(orderId: String, newStatus: Int, message: String) {
        FirebaseDatabase.getInstance().getReference("Orders")
            .child(orderId).child("status").setValue(newStatus)
            .addOnSuccessListener {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateTrackingUI(status: Int) {
        val green = Color.parseColor("#4CAF50")
        val gray = Color.parseColor("#E0E0E0")
        val darkBrown = Color.parseColor("#3E2723")
        val lightGray = Color.parseColor("#9E9E9E")

        setCircle(binding.circleStep1, green)
        binding.tvStep1.setTextColor(darkBrown)
        binding.tvStep1.setTypeface(null, Typeface.BOLD)

        val s2 = status >= 1
        setCircle(binding.circleStep2, if (s2) green else gray)
        binding.tvStep2Icon.visibility = if (s2) View.VISIBLE else View.INVISIBLE
        binding.tvStep2.setTextColor(if (s2) darkBrown else lightGray)
        binding.tvStep2.setTypeface(null, if (s2) Typeface.BOLD else Typeface.NORMAL)
        binding.line1.setBackgroundColor(if (s2) green else gray)

        val s3 = status >= 2
        setCircle(binding.circleStep3, if (s3) green else gray)
        binding.tvStep3Icon.visibility = if (s3) View.VISIBLE else View.INVISIBLE
        binding.tvStep3.setTextColor(if (s3) darkBrown else lightGray)
        binding.tvStep3.setTypeface(null, if (s3) Typeface.BOLD else Typeface.NORMAL)
        binding.line2.setBackgroundColor(if (s3) green else gray)
    }

    private fun setCircle(view: View, color: Int) {
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
    }

    data class DrinkItem(val name: String, val qty: Int, val options: String)

    private fun parseItemsSummary(summary: String): List<DrinkItem> {
        val result = mutableListOf<DrinkItem>()
        val lines = summary.split("\n").filter { it.isNotBlank() }
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("●")) {
                val clean = line.removePrefix("●").trim()
                val qtyEnd = clean.indexOf("x ")
                val qty = if (qtyEnd >= 0) clean.substring(0, qtyEnd).trim().toIntOrNull() ?: 1 else 1
                val rest = if (qtyEnd >= 0) clean.substring(qtyEnd + 2) else clean
                val name = rest.substringBefore("(").trim()
                val sizeOpt = rest.substringAfter("(", "").removeSuffix(")").trim()
                val optParts = mutableListOf<String>()
                if (sizeOpt.isNotEmpty()) optParts.add(sizeOpt)
                i++
                while (i < lines.size && lines[i].trim().startsWith("+")) {
                    optParts.add(lines[i].trim().removePrefix("+").trim())
                    i++
                }
                result.add(DrinkItem(name, qty, optParts.joinToString(", ")))
            } else i++
        }
        return result
    }

    inner class CartItemAdapter(private val list: List<Cart>) :
        RecyclerView.Adapter<CartItemAdapter.VH>() {
        inner class VH(val b: ItemTrackDrinkBinding) : RecyclerView.ViewHolder(b.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemTrackDrinkBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        override fun onBindViewHolder(holder: VH, position: Int) {
            val c = list[position]
            holder.b.tvTrackDrinkName.text = c.drinkName
            holder.b.tvTrackDrinkPrice.text = formatVnd(
                (c.drinkPrice + c.sizePrice + c.toppingPrice) * c.quantity
            )
            holder.b.tvTrackDrinkQty.text = "x${c.quantity}"
            val opts = mutableListOf<String>()
            if (c.size.isNotBlank()) opts.add(c.size)
            if (c.ice.isNotBlank()) opts.add(c.ice)
            if (c.sugar.isNotBlank()) opts.add(c.sugar)
            if (c.toppings.isNotBlank()) opts.add("Topping: ${c.toppings}")
            if (c.note.isNotBlank()) opts.add("Ghi chú: ${c.note}")
            holder.b.tvTrackDrinkOptions.text = opts.joinToString(", ")

            // Load ảnh — sau enrichImagesAndBind, drinkImage chắc chắn có URL nếu tồn tại
            if (c.drinkImage.isNotBlank()) {
                Glide.with(holder.itemView.context)
                    .load(c.drinkImage)
                    .placeholder(ColorDrawable(Color.parseColor("#E0E0E0")))
                    .error(ColorDrawable(Color.parseColor("#E0E0E0")))
                    .centerCrop()
                    .into(holder.b.imgTrackDrink)
            } else {
                holder.b.imgTrackDrink.setBackgroundColor(Color.parseColor("#E0E0E0"))
            }
        }
        override fun getItemCount() = list.size
    }

    inner class ParsedItemAdapter(private val list: List<DrinkItem>) :
        RecyclerView.Adapter<ParsedItemAdapter.VH>() {
        inner class VH(val b: ItemTrackDrinkBinding) : RecyclerView.ViewHolder(b.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemTrackDrinkBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = list[position]
            holder.b.tvTrackDrinkName.text = item.name
            holder.b.tvTrackDrinkOptions.text = item.options
            holder.b.tvTrackDrinkQty.text = "x${item.qty}"
            holder.b.tvTrackDrinkPrice.text = ""
            holder.b.imgTrackDrink.setBackgroundColor(Color.parseColor("#E0E0E0"))
        }
        override fun getItemCount() = list.size
    }

    private fun formatVnd(price: Double) =
        String.format("%,.0f", price).replace(",", ".") + "vnd"
}