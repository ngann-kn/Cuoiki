package com.example.cafemanagement.controller

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.cafemanagement.databinding.ActivityVoucherBinding
import com.example.cafemanagement.databinding.ItemVoucherBinding
import com.example.cafemanagement.model.Voucher
import com.google.firebase.database.*

class VoucherActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVoucherBinding
    private lateinit var database: DatabaseReference
    private var voucherList = ArrayList<Voucher>()
    private lateinit var adapter: VoucherListAdapter
    private var isCustomer = false
    private var currentVoucher = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVoucherBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isCustomer     = intent.getBooleanExtra("IS_CUSTOMER", false)
        currentVoucher = intent.getStringExtra("CURRENT_VOUCHER") ?: ""

        binding.btnBack.setOnClickListener { finish() }
        database = FirebaseDatabase.getInstance().getReference("Vouchers")

        // Chế độ khách hàng: ẩn search, ẩn FAB, đổi title
        if (isCustomer) {
            binding.tvVoucherTitle.text   = "Khuyến mại"
            binding.layoutSearch.visibility = View.GONE
            binding.fabAddVoucher.visibility = View.GONE
        } else {
            binding.tvVoucherTitle.text  = "Chương Trình Khuyến Mãi"
            binding.layoutSearch.visibility = View.VISIBLE
            binding.fabAddVoucher.visibility = View.VISIBLE
        }

        val lm = LinearLayoutManager(this)
        binding.rvVouchers.layoutManager = lm
        binding.rvVouchers.addItemDecoration(DividerItemDecoration(this, lm.orientation))

        adapter = VoucherListAdapter(voucherList,
            onEditClick   = { v -> startActivity(Intent(this, AddVoucherActivity::class.java).putExtra("VOUCHER_EDIT", v)) },
            onDeleteClick = { v -> deleteVoucher(v) },
            onSelectClick = { v ->
                val result = Intent()
                result.putExtra("voucher_code", v.code)
                setResult(RESULT_OK, result)
                finish()
            }
        )
        binding.rvVouchers.adapter = adapter

        loadVouchers()

        binding.edtSearchVoucher.addTextChangedListener { text ->
            val q = text?.toString()?.trim()?.lowercase() ?: ""
            adapter.updateData(voucherList.filter { it.code.lowercase().contains(q) || it.description.lowercase().contains(q) })
        }

        binding.fabAddVoucher.setOnClickListener {
            startActivity(Intent(this, AddVoucherActivity::class.java))
        }
    }

    private fun loadVouchers() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                voucherList.clear()
                for (data in snapshot.children) {
                    data.getValue(Voucher::class.java)?.let { voucherList.add(it) }
                }
                adapter.updateData(voucherList)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun deleteVoucher(v: Voucher) {
        AlertDialog.Builder(this)
            .setTitle("Xóa Khuyến Mãi")
            .setMessage("Xóa mã '${v.code}'?")
            .setPositiveButton("Xóa") { _, _ ->
                database.child(v.id).removeValue().addOnSuccessListener {
                    Toast.makeText(this, "Đã xóa!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null).show()
    }

    // ─── Inner Adapter ────────────────────────────────────────────────────────

    inner class VoucherListAdapter(
        private var list: List<Voucher>,
        private val onEditClick:   (Voucher) -> Unit,
        private val onDeleteClick: (Voucher) -> Unit,
        private val onSelectClick: (Voucher) -> Unit
    ) : RecyclerView.Adapter<VoucherListAdapter.VH>() {

        inner class VH(val b: ItemVoucherBinding) : RecyclerView.ViewHolder(b.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemVoucherBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val v = list[position]

            // Nền tròn cho icon (màu đỏ thương hiệu)
            holder.b.viewVoucherCircle.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#C62828"))
            }
            holder.b.tvVoucherDiscount.text = "-${v.discount}%"
            holder.b.tvVoucherCode.text     = "Giảm giá ${v.discount}%"
            holder.b.tvVoucherDesc.text     = v.description
            holder.b.tvVoucherMinOrder.text = if (v.minOrder > 0)
                "Đơn tối thiểu ${formatVnd(v.minOrder)}" else "Áp dụng cho mọi đơn hàng"
            holder.b.tvVoucherExpiry.text   = if (v.expiryDate.isNotEmpty()) "HSD: ${v.expiryDate}" else ""

            if (isCustomer) {
                holder.b.layoutAdminActions.visibility = View.GONE
                // Hiện checkmark nếu đang được áp dụng
                holder.b.tvVoucherCheck.visibility =
                    if (v.code == currentVoucher) View.VISIBLE else View.INVISIBLE
                holder.b.root.setOnClickListener { onSelectClick(v) }
            } else {
                holder.b.tvVoucherCheck.visibility = View.INVISIBLE
                holder.b.layoutAdminActions.visibility = View.VISIBLE
                holder.b.btnEditVoucher.setOnClickListener   { onEditClick(v) }
                holder.b.btnDeleteVoucher.setOnClickListener { onDeleteClick(v) }
                holder.b.root.setOnClickListener(null)
            }
        }

        override fun getItemCount() = list.size

        fun updateData(newList: List<Voucher>) {
            list = newList; notifyDataSetChanged()
        }
    }

    private fun formatVnd(price: Double) =
        String.format("%,.0f", price).replace(",", ".") + "vnd"
}
