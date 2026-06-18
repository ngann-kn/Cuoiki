package com.example.cafemanagement.controller

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.cafemanagement.R
import com.example.cafemanagement.databinding.ActivityCustomerMenuBinding
import com.example.cafemanagement.model.Cart
import com.example.cafemanagement.model.Category
import com.example.cafemanagement.model.Drink
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class CustomerMenuActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerMenuBinding
    private lateinit var database: DatabaseReference
    private lateinit var drinkAdapter: CustomerDrinkAdapter

    private var allDrinks       = ArrayList<Drink>()
    private var displayedDrinks = ArrayList<Drink>()

    private var categoryMap = HashMap<String, String>()

    private var selectedCategory = "Tất cả"
    private var selectedFilter   = "ALL"

    private var cartListener: ValueEventListener? = null
    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerMenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance().reference

        binding.rvDrinks.layoutManager = LinearLayoutManager(this)
        drinkAdapter = CustomerDrinkAdapter(displayedDrinks, false) { drink ->
            startActivity(Intent(this, DrinkDetailActivity::class.java).putExtra("DRINK_ID", drink.id))
        }
        binding.rvDrinks.adapter = drinkAdapter

        setupBottomNav()
        setupCategoryClickListeners()
        setupFilterClickListeners()
        setupSearchBar()

        loadCategoriesThenDrinks()

        binding.layoutCartSummary.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        checkCartStatus()
    }

    override fun onPause() {
        super.onPause()
        cartListener?.let {
            FirebaseDatabase.getInstance().getReference("Cart")
                .child(currentUserId).removeEventListener(it)
        }
    }

    private fun loadCategoriesThenDrinks() {
        database.child("Categories").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                categoryMap.clear()
                for (data in snapshot.children) {
                    val cat = data.getValue(Category::class.java)
                    if (cat != null) categoryMap[cat.id] = cat.name
                }
                loadDrinksFromFirebase()
            }
            override fun onCancelled(error: DatabaseError) {
                loadDrinksFromFirebase()
            }
        })
    }

    private fun checkCartStatus() {
        if (currentUserId.isEmpty()) return
        val cartRef = FirebaseDatabase.getInstance().getReference("Cart").child(currentUserId)
        cartListener = cartRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var totalItems = 0
                var totalPrice = 0.0
                var firstName  = ""
                for (data in snapshot.children) {
                    val item = data.getValue(Cart::class.java) ?: continue
                    totalItems += item.quantity
                    totalPrice += (item.drinkPrice + item.sizePrice + item.toppingPrice) * item.quantity
                    if (firstName.isEmpty()) firstName = item.drinkName
                }
                if (totalItems > 0) {
                    binding.layoutCartSummary.visibility = View.VISIBLE
                    binding.tvCartSummaryCount.text  = "$totalItems đồ uống"
                    binding.tvCartSummaryName.text   = firstName
                    binding.tvCartSummaryTotal.text  = formatVnd(totalPrice)
                } else {
                    binding.layoutCartSummary.visibility = View.GONE
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun loadDrinksFromFirebase() {
        database.child("Drinks").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                allDrinks.clear()
                for (data in snapshot.children) {
                    data.getValue(Drink::class.java)?.let { allDrinks.add(it) }
                }
                applyFilters()
                setupBanner(allDrinks)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun setupBanner(drinks: ArrayList<Drink>) {
        binding.viewFlipper.removeAllViews()
        drinks.filter { it.imageUrl.isNotEmpty() }.take(5).forEach { drink ->
            val iv = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            Glide.with(this).load(drink.imageUrl)
                .placeholder(R.drawable.ic_launcher_background).into(iv)
            binding.viewFlipper.addView(iv)
        }
        if (binding.viewFlipper.childCount > 0) {
            binding.viewFlipper.flipInterval = 3000
            binding.viewFlipper.isAutoStart  = true
            binding.viewFlipper.startFlipping()
        }
    }

    private fun setupSearchBar() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { applyFilters() }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupCategoryClickListeners() {
        val cats = listOf(binding.btnCatAll, binding.btnCatCoffee, binding.btnCatMilkTea, binding.btnCatSmoothie)
        binding.btnCatAll.setOnClickListener      { updateCategoryUI("Tất cả",  cats) }
        binding.btnCatCoffee.setOnClickListener   { updateCategoryUI("Cà phê",  cats) }
        binding.btnCatMilkTea.setOnClickListener  { updateCategoryUI("Trà sữa", cats) }
        binding.btnCatSmoothie.setOnClickListener { updateCategoryUI("Sinh tố", cats) }
    }

    private fun updateCategoryUI(category: String, buttons: List<TextView>) {
        selectedCategory = category
        buttons.forEach { btn ->
            val btnText = btn.text.toString()
            val isSelected = when (category) {
                "Tất cả"  -> btn.id == R.id.btnCatAll
                "Cà phê"  -> btnText.equals("CÀ PHÊ", ignoreCase = true)
                "Trà sữa" -> btnText.equals("TRÀ SỮA", ignoreCase = true)
                "Sinh tố" -> btnText.equals("SINH TỐ", ignoreCase = true)
                else      -> false
            }
            if (isSelected) {
                btn.setBackgroundResource(R.drawable.bg_category_selected)
                btn.setTextColor(ContextCompat.getColor(this, android.R.color.white))
            } else {
                btn.setBackgroundResource(R.drawable.bg_category_unselected)
                btn.setTextColor(ContextCompat.getColor(this, R.color.coffee_dark))
            }
        }
        applyFilters()
    }

    private fun setupFilterClickListeners() {
        val filters = listOf(binding.btnFilterAll, binding.btnFilterRating, binding.btnFilterPrice, binding.btnFilterPromo)
        binding.btnFilterAll.setOnClickListener    { updateFilterUI("ALL",    binding.btnFilterAll,    filters) }
        binding.btnFilterRating.setOnClickListener { updateFilterUI("RATING", binding.btnFilterRating, filters) }
        binding.btnFilterPrice.setOnClickListener  { updateFilterUI("PRICE",  binding.btnFilterPrice,  filters) }
        binding.btnFilterPromo.setOnClickListener  { updateFilterUI("PROMO",  binding.btnFilterPromo,  filters) }
    }

    private fun updateFilterUI(mode: String, selected: TextView, buttons: List<TextView>) {
        selectedFilter = mode
        buttons.forEach { btn ->
            if (btn == selected) {
                btn.setTextColor(ContextCompat.getColor(this, R.color.coffee_dark))
                btn.setTypeface(null, Typeface.BOLD)
            } else {
                btn.setTextColor(ContextCompat.getColor(this, R.color.coffee_light))
                btn.setTypeface(null, Typeface.NORMAL)
            }
        }
        applyFilters()
    }

    private fun applyFilters() {
        displayedDrinks.clear()
        val keyword = binding.etSearch.text.toString().trim().lowercase()

        allDrinks.forEach { drink ->
            val catName = categoryMap[drink.categoryId] ?: ""
            val matchCat = selectedCategory == "Tất cả" ||
                    catName.equals(selectedCategory, ignoreCase = true)
            val matchSearch = drink.name.lowercase().contains(keyword)
            if (matchCat && matchSearch) displayedDrinks.add(drink)
        }

        when (selectedFilter) {
            "PRICE"  -> displayedDrinks.sortBy { it.price }
            "PROMO"  -> displayedDrinks.sortByDescending { it.discount }
            "RATING" -> displayedDrinks.sortBy { it.name }
        }
        drinkAdapter.notifyDataSetChanged()
    }

    private fun setupBottomNav() {
        binding.bottomNavigation.selectedItemId = R.id.nav_home
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home    -> true
                R.id.nav_history -> {
                    startActivity(Intent(this, HistoryActivity::class.java))
                    overridePendingTransition(0, 0); true
                }
                R.id.nav_account -> {
                    val intent = Intent(this, ProfileActivity::class.java)
                    intent.putExtra("IS_CUSTOMER", true)
                    startActivity(intent)
                    overridePendingTransition(0, 0); true
                }
                else -> false
            }
        }
    }

    private fun formatVnd(price: Double) =
        String.format("%,.0f", price).replace(",", ".") + "vnd"
}