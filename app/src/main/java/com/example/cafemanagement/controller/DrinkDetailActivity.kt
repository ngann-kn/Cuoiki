package com.example.cafemanagement.controller

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.cafemanagement.R
import com.example.cafemanagement.databinding.ActivityDrinkDetailBinding
import com.example.cafemanagement.model.Cart
import com.example.cafemanagement.model.Drink
import com.example.cafemanagement.model.Topping
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class DrinkDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDrinkDetailBinding
    private lateinit var database: DatabaseReference

    private var quantity = 1
    private var basePrice = 0.0
    private var sizePrice = 0.0
    private var currentDrink: Drink? = null
    private var drinkId: String = ""

    private val toppingList      = ArrayList<Topping>()
    private val selectedToppings = ArrayList<Topping>()

    // Màu nền cho trạng thái chọn / chưa chọn
    private val colorSelected   = Color.parseColor("#3E2723")
    private val colorUnselected = Color.parseColor("#EEEEEE")
    private val textSelected    = Color.WHITE
    private val textUnselected  = Color.parseColor("#3E2723")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDrinkDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance().reference
        drinkId  = intent.getStringExtra("DRINK_ID") ?: ""

        if (drinkId.isEmpty()) {
            Toast.makeText(this, "Không tìm thấy đồ uống!", Toast.LENGTH_SHORT).show()
            finish(); return
        }

        binding.btnBack.setOnClickListener { finish() }

        // Click vào dòng rating → mở RatingActivity
        binding.layoutRatingRow.setOnClickListener {
            val intent = Intent(this, RatingActivity::class.java)
            intent.putExtra("DRINK_ID", drinkId)
            intent.putExtra("DRINK_NAME", currentDrink?.name ?: "")
            intent.putExtra("MODE", "drink")
            startActivity(intent)
        }

        loadDrinkDetails()
        loadToppings()
        loadAverageRating()
        setupQuantityButtons()
        setupAddToCartButton()
        setupRadioListeners()
    }

    // ─── RADIO LISTENERS (cập nhật màu khi chọn) ─────────────────────────────

    private fun setupRadioListeners() {
        // Đồ uống: Đá / Nóng
        binding.radioIce.setOnCheckedChangeListener { _, checkedId ->
            updateRadioGroupUI(checkedId,
                listOf(binding.rbIce100, binding.rbIce0))
        }
        // Kích thước: Nhỏ / Vừa / Lớn
        binding.radioSize.setOnCheckedChangeListener { _, checkedId ->
            updateRadioGroupUI(checkedId,
                listOf(binding.rbSmall, binding.rbMedium, binding.rbLarge))
            calculatePrice()
        }
        // Đường: Bình thường / Giảm bớt
        binding.radioSugar.setOnCheckedChangeListener { _, checkedId ->
            updateRadioGroupUI(checkedId,
                listOf(binding.rbSugar100, binding.rbSugar50))
        }
        // Đá mức: Bình thường / Giảm bớt
        binding.radioIceLevel.setOnCheckedChangeListener { _, checkedId ->
            updateRadioGroupUI(checkedId,
                listOf(binding.rbIceNormal, binding.rbIceLess))
        }

        // Set trạng thái mặc định ban đầu
        updateRadioGroupUI(R.id.rbIce100,   listOf(binding.rbIce100, binding.rbIce0))
        updateRadioGroupUI(R.id.rbSmall,    listOf(binding.rbSmall, binding.rbMedium, binding.rbLarge))
        updateRadioGroupUI(R.id.rbSugar100, listOf(binding.rbSugar100, binding.rbSugar50))
        updateRadioGroupUI(R.id.rbIceNormal,listOf(binding.rbIceNormal, binding.rbIceLess))
    }

    private fun updateRadioGroupUI(checkedId: Int, buttons: List<RadioButton>) {
        buttons.forEach { rb ->
            if (rb.id == checkedId) {
                rb.setBackgroundColor(colorSelected)
                rb.setTextColor(textSelected)
                rb.background = androidx.core.content.ContextCompat.getDrawable(
                    this, R.drawable.bg_category_selected)
                rb.setTextColor(Color.WHITE)
            } else {
                rb.background = androidx.core.content.ContextCompat.getDrawable(
                    this, R.drawable.bg_category_unselected)
                rb.setTextColor(textUnselected)
            }
        }
    }

    // ─── LOAD DATA ────────────────────────────────────────────────────────────

    private fun loadDrinkDetails() {
        database.child("Drinks").child(drinkId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    currentDrink = snapshot.getValue(Drink::class.java)
                    currentDrink?.let { drink ->
                        binding.tvDrinkNameDetail.text = drink.name
                        basePrice = drink.price
                        calculatePrice()
                        binding.tvDrinkDesc.text = drink.description.ifEmpty { "" }
                        if (drink.imageUrl.isNotEmpty()) {
                            Glide.with(this@DrinkDetailActivity)
                                .load(drink.imageUrl)
                                .placeholder(R.drawable.ic_launcher_background)
                                .into(binding.imgDrinkDetail)
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadToppings() {
        database.child("Toppings")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    binding.layoutToppings.removeAllViews()
                    toppingList.clear()

                    for (data in snapshot.children) {
                        val topping = data.getValue(Topping::class.java) ?: continue
                        toppingList.add(topping)

                        // Row: tên — giá bên phải — checkbox
                        val row = LinearLayout(this@DrinkDetailActivity).apply {
                            orientation = LinearLayout.HORIZONTAL
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).also { it.setMargins(0, 8, 0, 8) }
                        }

                        val tvName = android.widget.TextView(this@DrinkDetailActivity).apply {
                            text = topping.name
                            textSize = 14f
                            setTextColor(Color.parseColor("#333333"))
                            layoutParams = LinearLayout.LayoutParams(0,
                                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        }

                        val tvPrice = android.widget.TextView(this@DrinkDetailActivity).apply {
                            text = "+${topping.price.toInt()}vnd"
                            textSize = 14f
                            setTextColor(Color.parseColor("#757575"))
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).also { it.setMargins(0, 0, 12, 0) }
                        }

                        val cb = CheckBox(this@DrinkDetailActivity).apply {
                            buttonTintList = ColorStateList.valueOf(Color.parseColor("#3E2723"))
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT)
                            setOnCheckedChangeListener { _, isChecked ->
                                if (isChecked) selectedToppings.add(topping)
                                else selectedToppings.remove(topping)
                                calculatePrice()
                            }
                        }

                        row.addView(tvName); row.addView(tvPrice); row.addView(cb)
                        binding.layoutToppings.addView(row)
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadAverageRating() {
        database.child("Feedback")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var total = 0.0; var count = 0
                    for (data in snapshot.children) {
                        if (data.child("drinkId").getValue(String::class.java) == drinkId) {
                            total += data.child("rating").value?.toString()?.toDoubleOrNull() ?: 0.0
                            count++
                        }
                    }
                    if (count > 0) {
                        val avg = total / count
                        binding.tvRating.text = String.format("%.1f (%d)", avg, count)
                        binding.ratingBar.rating = avg.toFloat()
                    } else {
                        binding.tvRating.text = "Xếp hạng và đánh giá"
                        binding.ratingBar.rating = 0f
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    // ─── TÍNH GIÁ ─────────────────────────────────────────────────────────────

    private fun calculatePrice() {
        val toppingTotal = selectedToppings.sumOf { it.price }
        sizePrice = when {
            binding.rbMedium.isChecked -> 5000.0
            binding.rbLarge.isChecked  -> 10000.0
            else -> 0.0
        }
        val total = (basePrice + toppingTotal + sizePrice) * quantity
        val text  = "${total.toInt()}đ"
        binding.tvDrinkPriceDetail.text = text
        binding.tvTotalBottom.text      = text
    }

    // ─── QUANTITY ─────────────────────────────────────────────────────────────

    private fun setupQuantityButtons() {
        binding.tvQuantity.text = quantity.toString()
        binding.btnMinus.setOnClickListener {
            if (quantity > 1) { quantity--; binding.tvQuantity.text = quantity.toString(); calculatePrice() }
        }
        binding.btnPlus.setOnClickListener {
            quantity++; binding.tvQuantity.text = quantity.toString(); calculatePrice()
        }
    }

    // ─── ADD TO CART ──────────────────────────────────────────────────────────

    private fun setupAddToCartButton() {
        binding.btnAddToCartReal.setOnClickListener {
            val drink = currentDrink ?: return@setOnClickListener
            val uid   = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            if (uid.isEmpty()) {
                Toast.makeText(this, "Bạn chưa đăng nhập!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val toppingNames = selectedToppings.joinToString(", ") { it.name }
            val toppingPrice = selectedToppings.sumOf { it.price }

            val size = when {
                binding.rbMedium.isChecked -> "Vừa"
                binding.rbLarge.isChecked  -> "Lớn"
                else -> "Nhỏ"
            }
            val iceType   = if (binding.rbIce0.isChecked) "Nóng" else "Đá"
            val sugarLv   = if (binding.rbSugar50.isChecked) "Giảm bớt" else "Bình thường"
            val iceLv     = if (binding.rbIceLess.isChecked) "Giảm bớt" else "Bình thường"

            val cartId = database.child("Cart").child(uid).push().key ?: return@setOnClickListener

            val cart = Cart(
                id           = cartId,
                userId       = uid,
                drinkId      = drink.id,
                drinkName    = drink.name,
                drinkPrice   = drink.price,
                drinkImage   = drink.imageUrl,
                quantity     = quantity,
                size         = size,
                sizePrice    = sizePrice,
                toppings     = toppingNames,
                toppingPrice = toppingPrice,
                sugar        = sugarLv,
                ice          = "$iceType, Đá $iceLv"
            )

            database.child("Cart").child(uid).child(cartId).setValue(cart)
                .addOnSuccessListener {
                    Toast.makeText(this, "Đã thêm vào giỏ hàng!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Thất bại, thử lại!", Toast.LENGTH_SHORT).show()
                }
        }
    }
}
