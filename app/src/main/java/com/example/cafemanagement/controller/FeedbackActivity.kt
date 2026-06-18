package com.example.cafemanagement.controller

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityFeedbackBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class FeedbackActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeedbackBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeedbackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUser = FirebaseAuth.getInstance().currentUser
        binding.edtFeedbackEmail.setText(currentUser?.email ?: "")

        binding.btnBack.setOnClickListener { finish() }

        binding.btnSubmitFeedback.setOnClickListener {
            val name    = binding.edtFeedbackName.text.toString().trim()
            val phone   = binding.edtFeedbackPhone.text.toString().trim()
            val email   = binding.edtFeedbackEmail.text.toString().trim()
            val content = binding.edtComment.text.toString().trim()

            if (name.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập họ và tên!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (content.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập nội dung phản hồi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val db  = FirebaseDatabase.getInstance().getReference("Feedbacks")
            val key = db.push().key ?: ""

            val feedbackData = hashMapOf(
                "name"    to name,
                "phone"   to phone,
                "email"   to email,
                "comment" to content,
                "time"    to System.currentTimeMillis()
            )

            db.child(key).setValue(feedbackData)
                .addOnSuccessListener {
                    Toast.makeText(this, "Gửi phản hồi thành công!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Gửi phản hồi thất bại!", Toast.LENGTH_SHORT).show()
                }
        }
    }
}