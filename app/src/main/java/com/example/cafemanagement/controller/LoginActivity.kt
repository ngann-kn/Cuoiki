package com.example.cafemanagement.controller

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.MainActivity
import com.example.cafemanagement.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.btnLogin.setOnClickListener {
            val email = binding.edtEmail.text.toString().trim()
            val password = binding.edtPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isSelectedAdmin = binding.rbAdmin.isChecked

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val uid = authResult.user?.uid ?: return@addOnSuccessListener
                    Log.d("LOGIN", "Auth OK - UID: $uid")

                    val userRef = FirebaseDatabase.getInstance()
                        .getReference("Users")
                        .child(uid)

                    userRef.get()
                        .addOnSuccessListener { snapshot ->
                            Log.d("LOGIN", "Snapshot exists: ${snapshot.exists()}")
                            Log.d("LOGIN", "Snapshot value: ${snapshot.value}")

                            if (!snapshot.exists()) {
                                auth.signOut()
                                Toast.makeText(
                                    this,
                                    "Tài khoản chưa có dữ liệu trong hệ thống, vui lòng đăng ký lại!",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@addOnSuccessListener
                            }

                            val roleInDb = snapshot.child("role").value?.toString() ?: "User"
                            Log.d("LOGIN", "Role in DB: $roleInDb")

                            val isActualAdmin = roleInDb.equals("Admin", ignoreCase = true)

                            when {
                                isSelectedAdmin && isActualAdmin -> {
                                    Toast.makeText(this, "Đăng nhập Admin thành công!", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this, MainActivity::class.java))
                                    finish()
                                }
                                isSelectedAdmin && !isActualAdmin -> {
                                    auth.signOut()
                                    Toast.makeText(this, "Tài khoản này không có quyền Quản trị viên!", Toast.LENGTH_LONG).show()
                                }
                                !isSelectedAdmin && !isActualAdmin -> {
                                    Toast.makeText(this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this, CustomerMenuActivity::class.java))
                                    finish()
                                }
                                else -> {
                                    auth.signOut()
                                    Toast.makeText(this, "Đây là tài khoản Admin, vui lòng chọn đúng vai trò!", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                        .addOnFailureListener { e ->
                            auth.signOut()
                            Log.e("LOGIN", "DB read failed: ${e.message}")
                            Toast.makeText(this, "Lỗi đọc dữ liệu: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Sai email hoặc mật khẩu!", Toast.LENGTH_SHORT).show()
                    Log.e("LOGIN", "Auth failed: ${e.message}")
                }
        }

        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}