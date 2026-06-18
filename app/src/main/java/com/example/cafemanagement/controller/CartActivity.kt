package com.example.cafemanagement.controller

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cafemanagement.databinding.ActivityCartBinding
import com.example.cafemanagement.model.Cart
import com.example.cafemanagement.model.Order
import com.example.cafemanagement.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class CartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCartBinding
    private lateinit var cartRef: DatabaseReference

    private var cartList = ArrayList<Cart>()
    private lateinit var adapter: CartAdapter

    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private var subTotal = 0.0
    private var discountPercent = 0
    private var finalTotal = 0.0
    private var discountAmount = 0.0

    // Lưu dữ liệu được chọn vào biến (không đọc từ TextView)
    private var selectedPaymentMethod = ""
    private var receiverName = ""
    private var receiverPhone = ""
    private var receiverAddress = ""
    private var appliedVoucherCode = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Back
        binding.btnBack.setOnClickListener { finish() }

        // Thêm vào giỏ hàng → về trang chủ
        binding.btnAddMore.setOnClickListener { finish() }

        cartRef = FirebaseDatabase.getInstance().getReference("Cart").child(currentUserId)

        setupRecyclerView()
        loadCart()

        // Phương thức thanh toán
        binding.layoutPaymentMethod.setOnClickListener {
            val intent = Intent(this, PaymentMethodActivity::class.java)
            intent.putExtra("CURRENT_METHOD", selectedPaymentMethod)

            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_PAYMENT)
        }

        // Địa chỉ giao hàng
        binding.layoutShippingAddress.setOnClickListener {

            @Suppress("DEPRECATION")
            startActivityForResult(
                Intent(this, ShippingAddressActivity::class.java),
                REQ_ADDRESS
            )
        }

        // Khuyến mại
        binding.layoutVoucher.setOnClickListener {

            val intent = Intent(this, VoucherActivity::class.java)

            intent.putExtra("IS_CUSTOMER", true)

            intent.putExtra("CURRENT_VOUCHER", appliedVoucherCode)

            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQ_VOUCHER)
        }

        // Đặt đơn hàng
        binding.btnCheckout.setOnClickListener {
            placeOrder()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK || data == null) return

        when (requestCode) {

            REQ_PAYMENT -> {

                val method = data.getStringExtra("payment_method") ?: return

                selectedPaymentMethod = method

                binding.tvSelectedPaymentMethod.text = method
            }

            REQ_ADDRESS -> {

                receiverName =
                    data.getStringExtra("receiver") ?: ""

                receiverPhone =
                    data.getStringExtra("phone") ?: ""

                receiverAddress =
                    data.getStringExtra("address") ?: ""

                updateAddressDisplay()

                // hidden views
                binding.tvAddressName.text =
                    receiverName

                binding.tvAddressPhone.text =
                    receiverPhone

                binding.tvAddressDetail.text =
                    receiverAddress
            }

            REQ_VOUCHER -> {

                val code =
                    data.getStringExtra("voucher_code") ?: return

                applyVoucherCode(code)
            }
        }
    }

    // ─────────────────────────────────────────────

    private fun updateAddressDisplay() {

        if (receiverName.isEmpty()) {

            binding.tvAddressSubtitle.text =
                "Chưa chọn địa chỉ giao hàng"

        } else {

            binding.tvAddressSubtitle.text =
                "$receiverName · $receiverPhone\n$receiverAddress"
        }
    }

    private fun applyVoucherCode(code: String) {

        FirebaseDatabase.getInstance()
            .getReference("Vouchers")
            .orderByChild("code")
            .equalTo(code)
            .addListenerForSingleValueEvent(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    if (!snapshot.exists()) {

                        Toast.makeText(
                            this@CartActivity,
                            "Mã không hợp lệ!",
                            Toast.LENGTH_SHORT
                        ).show()

                        return
                    }

                    for (data in snapshot.children) {

                        val vDiscount =
                            data.child("discount")
                                .value?.toString()
                                ?.toIntOrNull() ?: 0

                        val vMinOrder =
                            data.child("minOrder")
                                .value?.toString()
                                ?.toDoubleOrNull() ?: 0.0

                        if (subTotal < vMinOrder) {

                            Toast.makeText(
                                this@CartActivity,
                                "Đơn hàng chưa đủ ${
                                    formatVnd(vMinOrder)
                                } để dùng mã này!",
                                Toast.LENGTH_LONG
                            ).show()

                            return
                        }

                        appliedVoucherCode = code

                        discountPercent = vDiscount

                        binding.tvSelectedVoucher.text =
                            "$code (giảm $vDiscount%)"

                        calculateBill()

                        Toast.makeText(
                            this@CartActivity,
                            "Đã áp dụng mã $code!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    // ─────────────────────────────────────────────

    private fun setupRecyclerView() {

        binding.rvCart.layoutManager =
            LinearLayoutManager(this)

        adapter = CartAdapter(
            cartList,

            onIncrease = { cart ->
                updateQuantity(cart, 1)
            },

            onDecrease = { cart ->
                updateQuantity(cart, -1)
            },

            onDelete = { cart ->
                deleteItem(cart)
            }
        )

        binding.rvCart.adapter = adapter
    }

    private fun loadCart() {

        cartRef.addValueEventListener(object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                cartList.clear()

                subTotal = 0.0

                for (data in snapshot.children) {

                    val cart =
                        data.getValue(Cart::class.java)

                    if (cart != null) {

                        cartList.add(cart)

                        subTotal +=
                            (
                                    cart.drinkPrice +
                                            cart.sizePrice +
                                            cart.toppingPrice
                                    ) * cart.quantity
                    }
                }

                adapter.updateData(cartList)

                calculateBill()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun updateQuantity(
        cart: Cart,
        change: Int
    ) {

        val newQty = cart.quantity + change

        if (newQty > 0) {

            cartRef.child(cart.id)
                .child("quantity")
                .setValue(newQty)
        }
    }

    private fun deleteItem(cart: Cart) {

        cartRef.child(cart.id).removeValue()
    }

    private fun calculateBill() {

        discountAmount =
            subTotal * discountPercent / 100.0

        finalTotal =
            subTotal - discountAmount

        val totalItems =
            cartList.sumOf { it.quantity }

        binding.tvItemCount.text =
            "($totalItems đồ uống)"

        binding.tvSubTotal.text =
            formatVnd(subTotal)

        binding.tvDiscountAmount.text =
            "-${formatVnd(discountAmount)}"

        binding.tvFinalTotal.text =
            formatVnd(finalTotal)

        binding.tvBottomTotal.text =
            formatVnd(finalTotal)
    }

    // ─────────────────────────────────────────────
    // PLACE ORDER
    // ─────────────────────────────────────────────

    private fun placeOrder() {

        if (cartList.isEmpty()) {

            Toast.makeText(
                this,
                "Giỏ hàng rỗng!",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (selectedPaymentMethod.isEmpty()) {

            Toast.makeText(
                this,
                "Vui lòng chọn phương thức thanh toán!",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val cartSnapshot =
            ArrayList(cartList)

        val summary =
            StringBuilder()

        cartList.forEach { item ->

            summary.append(
                "● ${item.quantity}x ${item.drinkName} (${item.size})\n"
            )

            if (item.toppings.isNotEmpty()) {

                summary.append(
                    "   + Topping: ${item.toppings}\n"
                )
            }

            if (item.note.isNotEmpty()) {

                summary.append(
                    "   + Ghi chú: ${item.note}\n"
                )
            }
        }

        val transactionId =
            System.currentTimeMillis()

        val dateTime =
            SimpleDateFormat(
                "dd-MM-yyyy, hh:mm a",
                Locale.ENGLISH
            ).format(Date())

        FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(currentUserId)
            .addListenerForSingleValueEvent(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    val user =
                        snapshot.getValue(User::class.java)

                    val customerName =
                        user?.fullName ?: "Khách hàng"

                    val orderRef =
                        FirebaseDatabase.getInstance()
                            .getReference("Orders")

                    val orderId =
                        orderRef.push().key ?: return

                    val order = Order(

                        id = orderId,

                        userId = currentUserId,

                        customerName = customerName,

                        customerPhone = receiverPhone,

                        dateTime = dateTime,

                        totalPrice = finalTotal,

                        status = 0,

                        itemsSummary =
                            summary.toString().trim(),

                        address = receiverAddress,

                        note = "",

                        receiverName =
                            receiverName.ifEmpty {
                                customerName
                            },

                        receiverPhone = receiverPhone,

                        voucherCode =
                            appliedVoucherCode,

                        discountPercent =
                            discountPercent,

                        shippingFee = 0.0,

                        paymentMethod =
                            selectedPaymentMethod
                    )

                    // SAVE ORDER + CART ITEMS
                    orderRef.child(orderId)
                        .setValue(order)
                        .continueWithTask {

                            orderRef.child(orderId)
                                .child("cartItems")
                                .setValue(cartSnapshot)

                        }
                        .addOnCompleteListener { task ->

                            if (task.isSuccessful) {

                                cartRef.removeValue()

                                startActivity(

                                    Intent(
                                        this@CartActivity,
                                        InvoiceActivity::class.java
                                    ).apply {

                                        putExtra(
                                            "ORDER",
                                            order
                                        )

                                        putExtra(
                                            "CART_LIST",
                                            cartSnapshot
                                        )

                                        putExtra(
                                            "SUBTOTAL",
                                            subTotal
                                        )

                                        putExtra(
                                            "DISCOUNT",
                                            discountAmount
                                        )

                                        putExtra(
                                            "TRANSACTION_ID",
                                            transactionId
                                        )
                                    }
                                )

                                finish()

                            } else {

                                Toast.makeText(
                                    this@CartActivity,
                                    "Đặt hàng thất bại, thử lại!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                }

                override fun onCancelled(error: DatabaseError) {

                    Toast.makeText(
                        this@CartActivity,
                        "Lỗi kết nối!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun formatVnd(price: Double): String {

        return String.format(
            "%,.0f",
            price
        ).replace(",", ".") + "vnd"
    }

    companion object {

        const val REQ_PAYMENT = 1001

        const val REQ_ADDRESS = 1002

        const val REQ_VOUCHER = 1003
    }
}