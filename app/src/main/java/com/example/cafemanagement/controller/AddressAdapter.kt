package com.example.cafemanagement.controller

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.cafemanagement.databinding.ItemAddressBinding
import com.example.cafemanagement.model.Address

class AddressAdapter(
    private var list: ArrayList<Address>,
    private val onSelect: (Address) -> Unit
) : RecyclerView.Adapter<AddressAdapter.ViewHolder>() {

    inner class ViewHolder(val b: ItemAddressBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val b = ItemAddressBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(b)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val addr = list[position]

        holder.b.tvAddrFullName.text = addr.fullName
        holder.b.tvAddrPhone.text    = addr.phone
        holder.b.tvAddrDetail.text   = addr.addressDetail

        // Hiển thị checkmark nếu đang được chọn
        holder.b.ivAddrCheck.visibility =
            if (addr.isSelected) View.VISIBLE else View.INVISIBLE

        // Click → chọn địa chỉ này
        holder.b.root.setOnClickListener { onSelect(addr) }
    }

    override fun getItemCount() = list.size

    fun updateData(newList: ArrayList<Address>) {
        list = newList
        notifyDataSetChanged()
    }
}
