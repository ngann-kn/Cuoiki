package com.example.cafemanagement.controller

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityAddAddressBinding
import com.example.cafemanagement.model.Address
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class AddAddressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddAddressBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddAddressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnCancel.setOnClickListener { finish() }

        binding.btnAdd.setOnClickListener {
            val name    = binding.edtName.text.toString().trim()
            val phone   = binding.edtPhone.text.toString().trim()
            val address = binding.edtAddress.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty() || address.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
            val ref = FirebaseDatabase.getInstance().getReference("Addresses").child(userId)
            val id  = ref.push().key ?: return@setOnClickListener

            ref.child(id).setValue(Address(id, userId, name, phone, address, false))
                .addOnSuccessListener {
                    Toast.makeText(this, "Thêm địa chỉ thành công!", Toast.LENGTH_SHORT).show()
                    finish()
                }
        }
    }
}
