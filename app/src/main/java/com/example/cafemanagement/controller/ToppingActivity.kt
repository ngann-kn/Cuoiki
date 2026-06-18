package com.example.cafemanagement.controller

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cafemanagement.databinding.ActivityToppingBinding
import com.example.cafemanagement.databinding.ItemToppingBinding
import com.example.cafemanagement.model.Topping
import com.google.firebase.database.*

class ToppingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityToppingBinding
    private lateinit var database: DatabaseReference
    private var fullToppingsList = ArrayList<Topping>()
    private lateinit var toppingAdapter: ToppingListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityToppingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        database = FirebaseDatabase.getInstance().getReference("Toppings")

        // Cài đặt RecyclerView cuộn dọc mượt mà
        binding.rvToppings.layoutManager = LinearLayoutManager(this)
        toppingAdapter = ToppingListAdapter(fullToppingsList,
            onEditClick = { topping ->
                // Mở màn hình sửa và ném dữ liệu topping cũ sang
                val intent = Intent(this, AddToppingActivity::class.java)
                intent.putExtra("TOPPING_EDIT", topping)
                startActivity(intent)
            },
            onDeleteClick = { topping -> deleteToppingConfirm(topping) }
        )
        binding.rvToppings.adapter = toppingAdapter

        loadToppingsRealtime()

        // Bắt sự kiện gõ tìm kiếm real-time lọc chữ cái
        binding.edtSearchTopping.addTextChangedListener { text ->
            val query = text?.toString()?.trim()?.lowercase() ?: ""
            val filtered = fullToppingsList.filter { it.name.lowercase().contains(query) }
            toppingAdapter.updateData(filtered)
        }

        // Bắt sự kiện bấm nút dấu cộng (+) để thêm topping trống
        binding.fabAddTopping.setOnClickListener {
            startActivity(Intent(this, AddToppingActivity::class.java))
        }
    }

    private fun loadToppingsRealtime() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                fullToppingsList.clear()
                for (data in snapshot.children) {
                    val top = data.getValue(Topping::class.java)
                    if (top != null) fullToppingsList.add(top)
                }
                toppingAdapter.updateData(fullToppingsList)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun deleteToppingConfirm(topping: Topping) {
        AlertDialog.Builder(this)
            .setTitle("Xóa topping")
            .setMessage("Bạn có chắc muốn xóa '${topping.name}' không?")
            .setPositiveButton("Xóa") { _, _ ->
                database.child(topping.id).removeValue().addOnSuccessListener {
                    Toast.makeText(this, "Đã xóa thành công!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    // Inner class Adapter thiết kế trực quan hóa dòng ngang dữ liệu
    private class ToppingListAdapter(
        private var items: List<Topping>,
        private val onEditClick: (Topping) -> Unit,
        private val onDeleteClick: (Topping) -> Unit
    ) : RecyclerView.Adapter<ToppingListAdapter.ToppingViewHolder>() {

        class ToppingViewHolder(val itemBinding: ItemToppingBinding) : RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ToppingViewHolder {
            val b = ItemToppingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ToppingViewHolder(b)
        }

        override fun onBindViewHolder(holder: ToppingViewHolder, position: Int) {
            val currentItem = items[position]
            holder.itemBinding.tvToppingName.text = currentItem.name
            holder.itemBinding.tvToppingPrice.text = "Giá: ${currentItem.price.toLong()} VNĐ"

            holder.itemBinding.btnEditTopping.setOnClickListener { onEditClick(currentItem) }
            holder.itemBinding.btnDeleteTopping.setOnClickListener { onDeleteClick(currentItem) }
        }

        override fun getItemCount(): Int = items.size

        fun updateData(newItems: List<Topping>) {
            this.items = newItems
            notifyDataSetChanged()
        }
    }
}