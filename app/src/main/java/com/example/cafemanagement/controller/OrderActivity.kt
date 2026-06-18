package com.example.cafemanagement.controller

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cafemanagement.databinding.ActivityAdminOrdersBinding
import com.example.cafemanagement.model.Order
import com.google.firebase.database.*

class OrderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminOrdersBinding
    private lateinit var database: DatabaseReference
    private var allOrdersList = ArrayList<Order>()
    private lateinit var adapter: OrderAdapter
    private var currentTab = "PROCESSING"

    // Map lưu ảnh sản phẩm đầu tiên của mỗi đơn: orderId → imageUrl
    private val imageCache = HashMap<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminOrdersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        database = FirebaseDatabase.getInstance().getReference("Orders")
        binding.rvAdminOrders.layoutManager = LinearLayoutManager(this)

        adapter = OrderAdapter(
            ArrayList(),
            imageCache = imageCache,
            onStatusUpdateClick = { order -> updateOrderStatusNextStep(order) },
            onTrackClick = { order ->
                val intent = Intent(this, TrackOrderActivity::class.java)
                intent.putExtra("ORDER_ID", order.id)
                intent.putExtra("IS_ADMIN", true)
                startActivity(intent)
            },
            onInvoiceClick = { order ->
                val intent = Intent(this, InvoiceActivity::class.java)
                intent.putExtra("ORDER", order)
                intent.putExtra("SUBTOTAL", order.totalPrice)
                intent.putExtra("DISCOUNT", order.totalPrice * order.discountPercent / 100.0)
                intent.putExtra("TRANSACTION_ID", System.currentTimeMillis())
                startActivity(intent)
            }
        )
        binding.rvAdminOrders.adapter = adapter

        setupTabClickListeners()
        setupBottomNav()
        loadOrdersRealtime()
    }

    private fun loadOrdersRealtime() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                allOrdersList.clear()
                imageCache.clear()

                for (data in snapshot.children) {
                    try {
                        val order = Order()
                        order.id = data.child("id").getValue(String::class.java) ?: data.key ?: ""
                        order.userId = data.child("userId").getValue(String::class.java) ?: ""
                        order.customerName = data.child("customerName").getValue(String::class.java) ?: "Khách hàng"
                        order.customerPhone = data.child("customerPhone").getValue(String::class.java) ?: ""
                        order.dateTime = data.child("dateTime").getValue(String::class.java) ?: ""
                        order.totalPrice = data.child("totalPrice").getValue(Double::class.java) ?: 0.0
                        order.address = data.child("address").getValue(String::class.java) ?: ""
                        order.note = data.child("note").getValue(String::class.java) ?: ""
                        order.discountPercent = data.child("discountPercent").getValue(Int::class.java) ?: 0
                        order.itemsSummary = data.child("itemsSummary").getValue(String::class.java)
                            ?: data.child("orderDetails").getValue(String::class.java) ?: ""

                        val statusRaw = data.child("status").value
                        order.status = when (statusRaw) {
                            is Long -> statusRaw.toInt()
                            is Int -> statusRaw
                            is String -> statusRaw.toIntOrNull() ?: 0
                            else -> 0
                        }

                        // ── Đọc ảnh thẳng từ snapshot (đã có sẵn, không cần query thêm) ──
                        if (order.status == 3) {
                            val firstCartItem = data.child("cartItems").children.firstOrNull()
                            var imageUrl = firstCartItem
                                ?.child("drinkImage")
                                ?.getValue(String::class.java) ?: ""

                            // Nếu drinkImage trống, lưu drinkId để fallback
                            if (imageUrl.isEmpty()) {
                                val drinkId = firstCartItem
                                    ?.child("drinkId")
                                    ?.getValue(String::class.java) ?: ""
                                if (drinkId.isNotEmpty()) {
                                    imageUrl = "drinkId:$drinkId"
                                }
                            }
                            if (imageUrl.isNotEmpty()) {
                                imageCache[order.id] = imageUrl
                            }
                        }

                        allOrdersList.add(order)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                filterOrdersByCurrentTab()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@OrderActivity, "Lỗi kết nối Firebase!", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filterOrdersByCurrentTab() {
        val filteredList = if (currentTab == "PROCESSING") {
            allOrdersList.filter { it.status < 3 }
        } else {
            allOrdersList.filter { it.status == 3 }
        }
        adapter.updateList(filteredList.reversed())
    }

    private fun updateOrderStatusNextStep(order: Order) {
        if (order.status < 3) {
            database.child(order.id).child("status").setValue(order.status + 1)
                .addOnSuccessListener {
                    Toast.makeText(this, "Đã cập nhật tiến độ!", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun setupBottomNav() {
        binding.tvNavOrder.setTextColor(android.graphics.Color.parseColor("#3E2723"))
        binding.tvNavCategory.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
        binding.tvNavDrink.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
        binding.tvNavSettings.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))

        binding.navCategory.setOnClickListener { finish() }
        binding.navDrink.setOnClickListener {
            startActivity(Intent(this, DrinkActivity::class.java))
            finish()
        }
        binding.navOrder.setOnClickListener { /* đang ở đây */ }
        binding.navSettings.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    private fun setupTabClickListeners() {
        binding.tabProcessing.setOnClickListener {
            currentTab = "PROCESSING"
            binding.tvTabProcessing.setTextColor(android.graphics.Color.parseColor("#3E2723"))
            binding.indicatorProcessing.setBackgroundColor(android.graphics.Color.parseColor("#3E2723"))
            binding.tvTabCompleted.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
            binding.indicatorCompleted.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            filterOrdersByCurrentTab()
        }

        binding.tabCompleted.setOnClickListener {
            currentTab = "COMPLETED"
            binding.tvTabCompleted.setTextColor(android.graphics.Color.parseColor("#3E2723"))
            binding.indicatorCompleted.setBackgroundColor(android.graphics.Color.parseColor("#3E2723"))
            binding.tvTabProcessing.setTextColor(android.graphics.Color.parseColor("#9E9E9E"))
            binding.indicatorProcessing.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            filterOrdersByCurrentTab()
        }
    }
}