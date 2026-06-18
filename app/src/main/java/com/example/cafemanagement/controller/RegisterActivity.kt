package com.example.cafemanagement.controller

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.btnRegister.setOnClickListener {
            val email = binding.edtEmail.text.toString().trim()
            val password = binding.edtPassword.text.toString().trim()
            val confirmPass = binding.edtConfirmPassword.text.toString().trim()

            // Lấy lựa chọn quyền từ giao diện
            val isSelectedAdmin = binding.rbAdmin.isChecked

            if (email.isEmpty() || password.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPass) {
                Toast.makeText(this, "Mật khẩu không khớp!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 1. Tạo tài khoản Firebase Auth
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val uid = authResult.user?.uid ?: ""

                    // 2. Gán Role dựa trên nút tick
                    val role = if (isSelectedAdmin) "Admin" else "User"

                    // Tạo dữ liệu để đẩy lên Database
                    val userMap = hashMapOf(
                        "email" to email,
                        "role" to role
                    )

                    // 3. Đẩy lên Realtime Database để sau này Login còn kiểm tra
                    FirebaseDatabase.getInstance().getReference("Users").child(uid)
                        .setValue(userMap)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Đăng ký thành công! Vui lòng đăng nhập.", Toast.LENGTH_LONG).show()

                            // Đăng xuất ngay để bắt người dùng đăng nhập lại từ đầu bằng giao diện Login
                            auth.signOut()
                            finish() // Quay về trang đăng nhập
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Lỗi lưu dữ liệu: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Đăng ký thất bại: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }

        // Bấm chữ "Đăng nhập" để quay lại
        binding.tvLogin.setOnClickListener {
            finish()
        }
    }
}