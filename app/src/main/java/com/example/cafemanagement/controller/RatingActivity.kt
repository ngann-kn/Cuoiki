package com.example.cafemanagement.controller

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityRatingBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class RatingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRatingBinding
    private var drinkId: String = ""
    private var drinkName: String = ""
    // mode: "drink" = đánh giá đồ uống, "delivery" = đánh giá giao hàng
    private var mode: String = "drink"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRatingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        drinkId   = intent.getStringExtra("DRINK_ID") ?: ""
        drinkName = intent.getStringExtra("DRINK_NAME") ?: ""
        mode      = intent.getStringExtra("MODE") ?: "drink"

        binding.btnBack.setOnClickListener { finish() }

        if (mode == "delivery") {
            binding.tvRatingTitle.text = "Đánh giá quá trình giao hàng cho đơn hàng này"
        } else {
            binding.tvRatingTitle.text =
                if (drinkName.isNotEmpty()) "Bạn cảm thấy $drinkName như thế nào?"
                else "Bạn cảm thấy đồ uống này như thế nào?"
        }

        binding.btnSubmitRating.setOnClickListener {
            val rating  = binding.ratingBarSubmit.rating
            val comment = binding.edtRatingComment.text.toString().trim()

            if (rating == 0f) {
                Toast.makeText(this, "Vui lòng chọn số sao!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val currentUser = FirebaseAuth.getInstance().currentUser
            val email = currentUser?.email ?: "Khách vãng lai"

            val db  = FirebaseDatabase.getInstance().getReference("Feedback")
            val key = db.push().key ?: return@setOnClickListener

            val data = hashMapOf(
                "drinkId" to drinkId,
                "drinkName" to drinkName,
                "email"   to email,
                "rating"  to rating,
                "comment" to comment,
                "mode"    to mode,
                "time"    to System.currentTimeMillis()
            )

            db.child(key).setValue(data)
                .addOnSuccessListener {
                    Toast.makeText(this, "Gửi đánh giá thành công!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Gửi thất bại, thử lại!", Toast.LENGTH_SHORT).show()
                }
        }
    }
}
