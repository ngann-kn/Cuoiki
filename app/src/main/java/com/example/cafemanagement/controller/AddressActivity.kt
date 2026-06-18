package com.example.cafemanagement.controller

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cafemanagement.databinding.ActivityAddressBinding
import com.example.cafemanagement.model.Address
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class AddressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddressBinding
    private lateinit var database: DatabaseReference

    private val addressList = ArrayList<Address>()
    private lateinit var adapter: AddressAdapter

    private val currentUserId =
        FirebaseAuth.getInstance().currentUser?.uid ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAddressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance()
            .getReference("Addresses")
            .child(currentUserId)

        binding.rvAddress.layoutManager =
            LinearLayoutManager(this)

        adapter = AddressAdapter(
            addressList
        ) { selectedAddress ->
            selectAddress(selectedAddress)
        }

        binding.rvAddress.adapter = adapter

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnAddAddress.setOnClickListener {
            startActivity(
                Intent(
                    this,
                    AddAddressActivity::class.java
                )
            )
        }

        loadAddresses()
    }

    private fun loadAddresses() {

        database.addValueEventListener(object :
            ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                addressList.clear()

                for (data in snapshot.children) {

                    val address =
                        data.getValue(Address::class.java)

                    if (address != null) {
                        addressList.add(address)
                    }
                }

                adapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {

            }
        })
    }

    private fun selectAddress(selected: Address) {

        for (a in addressList) {

            database.child(a.id)
                .child("selected")
                .setValue(a.id == selected.id)
        }

        finish()
    }
}