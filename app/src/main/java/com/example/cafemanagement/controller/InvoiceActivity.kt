package com.example.cafemanagement.controller

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cafemanagement.databinding.ActivityInvoiceBinding
import com.example.cafemanagement.model.Cart
import com.example.cafemanagement.model.Order
import com.google.firebase.database.FirebaseDatabase
import java.util.Locale

class InvoiceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInvoiceBinding
    private var currentOrder: Order? = null
    private var cartItems = ArrayList<Cart>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInvoiceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.viewSuccessCircle.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor("#4CAF50".toColorInt())
        }

        try {

            @Suppress("UNCHECKED_CAST", "DEPRECATION")
            val passed = intent.getSerializableExtra("CART_LIST") as? ArrayList<Cart>

            if (passed != null) {
                cartItems = passed
            }

            val order: Order? =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getSerializableExtra("ORDER", Order::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getSerializableExtra("ORDER") as? Order
                }

            currentOrder = order

            val subTotal =
                intent.getDoubleExtra("SUBTOTAL", 0.0)

            val discount =
                intent.getDoubleExtra("DISCOUNT", 0.0)

            val transactionId =
                intent.getLongExtra(
                    "TRANSACTION_ID",
                    System.currentTimeMillis()
                )

            // =========================
            // THÔNG TIN HÓA ĐƠN
            // =========================

            binding.tvTransactionId.text =
                transactionId.toString()

            binding.tvDateTime.text =
                order?.dateTime ?: ""

            // =========================
            // DANH SÁCH SẢN PHẨM
            // =========================

            binding.rvInvoiceItems.layoutManager =
                LinearLayoutManager(this)

            binding.rvInvoiceItems.adapter =
                InvoiceItemAdapter(cartItems)

            binding.rvInvoiceItems.isNestedScrollingEnabled =
                false

            // =========================
            // THANH TOÁN
            // =========================

            binding.tvSubTotal.text =
                formatVnd(subTotal)

            binding.tvDiscount.text =
                if (discount > 0)
                    "-${formatVnd(discount)}"
                else
                    formatVnd(0.0)

            binding.tvTotal.text =
                formatVnd(
                    order?.totalPrice
                        ?: (subTotal - discount)
                )

            binding.tvPaymentMethod.text =
                if (
                    order != null &&
                    order.paymentMethod.isNotBlank()
                ) {
                    order.paymentMethod
                } else {
                    "Tiền mặt"
                }

            // =========================
            // ĐỊA CHỈ GIAO HÀNG
            // =========================

            if (
                order != null &&
                order.id.isNotBlank()
            ) {

                FirebaseDatabase.getInstance()
                    .getReference("Orders")
                    .child(order.id)
                    .get()
                    .addOnSuccessListener { snapshot ->

                        val receiverName =
                            snapshot.child("receiverName")
                                .getValue(String::class.java)
                                ?: ""

                        val receiverPhone =
                            snapshot.child("receiverPhone")
                                .getValue(String::class.java)
                                ?: ""

                        val address =
                            snapshot.child("address")
                                .getValue(String::class.java)
                                ?: ""

                        binding.tvReceiverName.text =
                            if (receiverName.isNotBlank())
                                receiverName
                            else
                                "—"

                        binding.tvReceiverPhone.text =
                            if (receiverPhone.isNotBlank())
                                receiverPhone
                            else
                                "—"

                        binding.tvDeliveryAddress.text =
                            if (address.isNotBlank())
                                address
                            else
                                "—"
                    }

            } else {

                binding.tvReceiverName.text = "—"

                binding.tvReceiverPhone.text = "—"

                binding.tvDeliveryAddress.text = "—"
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        // =========================
        // NÚT BACK
        // =========================

        binding.btnBack.setOnClickListener {
            goToTrack()
        }

        // =========================
        // NÚT THEO DÕI ĐƠN HÀNG
        // =========================

        binding.btnTrackOrder.setOnClickListener {
            goToTrack()
        }

        // =========================
        // BACK GESTURE
        // =========================

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    goToTrack()
                }
            }
        )
    }

    // =========================
    // CHUYỂN SANG TRACK ORDER
    // =========================

    private fun goToTrack() {

        val order = currentOrder

        if (order != null) {

            val intent =
                Intent(
                    this,
                    TrackOrderActivity::class.java
                )

            intent.putExtra("ORDER_ID", order.id)

            intent.putExtra("ORDER", order)

            if (cartItems.isNotEmpty()) {
                intent.putExtra("CART_LIST", cartItems)
            }

            startActivity(intent)
        }

        finish()
    }

    // =========================
    // FORMAT VNĐ
    // =========================

    private fun formatVnd(price: Double): String {

        return String.format(
            Locale.getDefault(),
            "%,.0f",
            price
        ).replace(",", ".") + " VNĐ"
    }
}