package com.example.cafemanagement.controller

import android.content.Intent
import android.graphics.Color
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
import com.example.cafemanagement.databinding.ActivityHistoryBinding
import com.example.cafemanagement.databinding.ItemHistoryBinding
import com.example.cafemanagement.model.Order
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private var allOrders   = ArrayList<Order>()
    private var displayList = ArrayList<Order>()
    private lateinit var adapter: HistoryAdapter
    private var currentTab = "PROCESSING"

    // Cache ảnh đồ uống: drinkName -> imageUrl
    private val drinkImageCache = HashMap<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        adapter = HistoryAdapter(displayList)
        binding.rvHistory.adapter = adapter

        loadDrinkImages()   // load ảnh trước
        setupTabs()
        loadOrderHistory()

        // Bottom nav
        binding.bottomNavigation.selectedItemId = R.id.nav_history
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, CustomerMenuActivity::class.java))
                    overridePendingTransition(0, 0); finish(); true
                }
                R.id.nav_history -> true
                R.id.nav_account -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    overridePendingTransition(0, 0); finish(); true
                }
                else -> false
            }
        }
    }

    // Load ảnh từ Drinks collection để map vào history items
    private fun loadDrinkImages() {
        FirebaseDatabase.getInstance().getReference("Drinks")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    for (data in snapshot.children) {
                        val name  = data.child("name").getValue(String::class.java) ?: continue
                        val image = data.child("imageUrl").getValue(String::class.java) ?: ""
                        drinkImageCache[name.lowercase()] = image
                    }
                    adapter.notifyDataSetChanged()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun setupTabs() {
        binding.tabProcessing.setOnClickListener {
            currentTab = "PROCESSING"
            binding.tvTabProcessing.setTextColor(Color.parseColor("#3E2723"))
            binding.indicatorProcessing.setBackgroundColor(Color.parseColor("#3E2723"))
            binding.tvTabCompleted.setTextColor(Color.parseColor("#9E9E9E"))
            binding.indicatorCompleted.setBackgroundColor(Color.TRANSPARENT)
            filterAndRefresh()
        }
        binding.tabCompleted.setOnClickListener {
            currentTab = "COMPLETED"
            binding.tvTabCompleted.setTextColor(Color.parseColor("#3E2723"))
            binding.indicatorCompleted.setBackgroundColor(Color.parseColor("#3E2723"))
            binding.tvTabProcessing.setTextColor(Color.parseColor("#9E9E9E"))
            binding.indicatorProcessing.setBackgroundColor(Color.TRANSPARENT)
            filterAndRefresh()
        }
    }

    private fun loadOrderHistory() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        FirebaseDatabase.getInstance().getReference("Orders")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    allOrders.clear()
                    for (data in snapshot.children) {
                        try {
                            val o = Order()
                            o.id             = data.child("id").getValue(String::class.java) ?: data.key ?: ""
                            o.userId         = data.child("userId").getValue(String::class.java) ?: ""
                            o.customerName   = data.child("customerName").getValue(String::class.java) ?: ""
                            o.customerPhone  = data.child("customerPhone").getValue(String::class.java) ?: ""
                            o.dateTime       = data.child("dateTime").getValue(String::class.java) ?: ""
                            o.totalPrice     = data.child("totalPrice").getValue(Double::class.java) ?: 0.0
                            o.address        = data.child("address").getValue(String::class.java) ?: ""
                            o.paymentMethod  = data.child("paymentMethod").getValue(String::class.java) ?: ""
                            o.discountPercent = data.child("discountPercent").getValue(Int::class.java) ?: 0
                            o.itemsSummary   = data.child("itemsSummary").getValue(String::class.java)
                                ?: data.child("orderDetails").getValue(String::class.java) ?: ""
                            val statusRaw = data.child("status").value
                            o.status = when (statusRaw) {
                                is Long -> statusRaw.toInt()
                                is Int  -> statusRaw
                                is String -> statusRaw.toIntOrNull() ?: 0
                                else -> 0
                            }
                            if (o.userId == uid) allOrders.add(o)
                        } catch (e: Exception) { e.printStackTrace() }
                    }
                    allOrders.reverse()
                    filterAndRefresh()
                }
                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@HistoryActivity, "Lỗi nạp lịch sử!", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun filterAndRefresh() {
        displayList.clear()
        if (currentTab == "PROCESSING") {
            displayList.addAll(allOrders.filter { it.status < 3 })
        } else {
            displayList.addAll(allOrders.filter { it.status == 3 })
        }
        adapter.notifyDataSetChanged()
    }

    // Lấy tên đồ uống đầu tiên từ itemsSummary
    private fun getFirstDrinkName(summary: String): String {
        val line = summary.split("\n").firstOrNull { it.isNotBlank() } ?: return ""
        val clean = line.removePrefix("●").trim()
        // "1x Coffee Cappuccino (Size...)" → lấy phần sau "x "
        val afterQty = clean.substringAfter("x ", clean)
        return afterQty.substringBefore("(").trim()
    }

    // Đếm số lượng đồ uống
    private fun countItems(summary: String): Int =
        summary.split("\n").count { it.trim().startsWith("●") }.coerceAtLeast(1)

    inner class HistoryAdapter(private val list: List<Order>) :
        RecyclerView.Adapter<HistoryAdapter.VH>() {

        inner class VH(val b: ItemHistoryBinding) : RecyclerView.ViewHolder(b.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val o = list[position]
            val b = holder.b

            // Mã đơn (13 ký tự đầu giống ảnh)
            b.tvOrderId.text = o.id.take(13)

            // Tên món đầu tiên
            val firstDrink = getFirstDrinkName(o.itemsSummary)
            b.tvOrderItems.text = firstDrink.ifEmpty { o.itemsSummary.take(30) }

            // Số đồ uống
            b.tvOrderDate.text = "(${countItems(o.itemsSummary)} đồ uống)"

            // Giá
            b.tvOrderTotal.text = formatVnd(o.totalPrice)

            // Ảnh: tìm từ cache theo tên đồ uống đầu tiên
            val imgUrl = drinkImageCache[firstDrink.lowercase()]
            if (!imgUrl.isNullOrEmpty()) {
                Glide.with(b.imgOrderDrink.context)
                    .load(imgUrl)
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(b.imgOrderDrink)
            } else {
                b.imgOrderDrink.setImageResource(R.drawable.ic_launcher_background)
            }

            if (currentTab == "PROCESSING") {
                // Tab Đang xử lý
                b.tvStatus.visibility      = View.GONE
                b.layoutRating.visibility  = View.GONE
                b.btnTrackOrder.visibility = View.VISIBLE
                b.arrowTrack.visibility    = View.VISIBLE
                b.btnInvoice.visibility    = View.GONE
                b.arrowInvoice.visibility  = View.GONE

                b.btnTrackOrder.setOnClickListener {
                    val intent = Intent(this@HistoryActivity, TrackOrderActivity::class.java)
                    intent.putExtra("ORDER_ID", o.id)
                    intent.putExtra("ORDER", o)
                    startActivity(intent)
                }
            } else {
                // Tab Hoàn thành
                b.tvStatus.visibility      = View.VISIBLE
                b.tvStatus.text            = "Thành công"
                b.tvStatus.setTextColor(Color.parseColor("#4CAF50"))
                b.btnTrackOrder.visibility = View.GONE
                b.arrowTrack.visibility    = View.GONE
                b.btnInvoice.visibility    = View.VISIBLE
                b.arrowInvoice.visibility  = View.VISIBLE

                b.btnInvoice.setOnClickListener {
                    val intent = Intent(this@HistoryActivity, InvoiceActivity::class.java)
                    intent.putExtra("ORDER", o)
                    intent.putExtra("SUBTOTAL", o.totalPrice)
                    intent.putExtra("DISCOUNT", o.totalPrice * o.discountPercent / 100.0)
                    intent.putExtra("TRANSACTION_ID", System.currentTimeMillis())
                    startActivity(intent)
                }

                // Đánh giá
                b.layoutRating.visibility = View.VISIBLE
                loadRatingForOrder(o.id, b)
            }
        }

        private fun loadRatingForOrder(orderId: String, b: ItemHistoryBinding) {
            b.btnRate.visibility    = View.VISIBLE
            b.ratingBarOrder.rating = 0f
            b.tvRatingComment.text  = ""

            b.btnRate.setOnClickListener {
                val intent = Intent(this@HistoryActivity, RatingActivity::class.java)
                intent.putExtra("MODE", "delivery")
                intent.putExtra("ORDER_ID", orderId)
                startActivity(intent)
            }

            FirebaseDatabase.getInstance().getReference("Feedback")
                .orderByChild("orderId").equalTo(orderId)
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        if (snapshot.exists()) {
                            for (data in snapshot.children) {
                                val rating  = data.child("rating").getValue(Float::class.java) ?: 0f
                                val comment = data.child("comment").getValue(String::class.java) ?: ""
                                b.ratingBarOrder.rating = rating
                                b.tvRatingComment.text  = comment
                                b.btnRate.visibility    = View.GONE
                            }
                        }
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
        }

        override fun getItemCount() = list.size
    }

    private fun formatVnd(price: Double) =
        String.format("%,.0f", price).replace(",", ".") + "vnd"
}
