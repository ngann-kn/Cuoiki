package com.example.cafemanagement.controller

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cafemanagement.databinding.ActivityShippingAddressBinding
import com.example.cafemanagement.model.Address
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class ShippingAddressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShippingAddressBinding

    private lateinit var adapter: AddressAdapter

    private var addressList = ArrayList<Address>()

    private val currentUserId =
        FirebaseAuth.getInstance().currentUser?.uid ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding =
            ActivityShippingAddressBinding.inflate(layoutInflater)

        setContentView(binding.root)

        adapter = AddressAdapter(addressList) {
            selectAddress(it)
        }

        binding.rvAddress.layoutManager =
            LinearLayoutManager(this)

        binding.rvAddress.adapter = adapter

        binding.btnAddAddress.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    AddAddressActivity::class.java
                )
            )
        }

        binding.btnBack.setOnClickListener {
            finish()
        }

        loadAddresses()
    }

    private fun loadAddresses() {

        FirebaseDatabase.getInstance()
            .getReference("Addresses")
            .child(currentUserId)
            .addValueEventListener(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    addressList.clear()

                    for (data in snapshot.children) {

                        val address =
                            data.getValue(Address::class.java)

                        if (address != null) {
                            addressList.add(address)
                        }
                    }

                    adapter.updateData(addressList)
                }

                override fun onCancelled(error: DatabaseError) {

                }
            })
    }

    private fun selectAddress(address: Address) {

        val ref = FirebaseDatabase.getInstance()
            .getReference("Addresses")
            .child(currentUserId)

        // Bỏ chọn tất cả
        for (item in addressList) {

            ref.child(item.id)
                .child("isSelected")
                .setValue(item.id == address.id)
        }

        // Trả dữ liệu về CartActivity
        val resultIntent = Intent()

        resultIntent.putExtra(
            "receiver",
            address.fullName
        )

        resultIntent.putExtra(
            "phone",
            address.phone
        )

        resultIntent.putExtra(
            "address",
            address.addressDetail
        )

        setResult(RESULT_OK, resultIntent)

        finish()
    }
}