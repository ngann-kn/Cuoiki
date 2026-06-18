package com.example.cafemanagement.controller

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.cafemanagement.databinding.ActivityProfileBinding
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val isCustomer = intent.getBooleanExtra("IS_CUSTOMER", false)
        val email = FirebaseAuth.getInstance().currentUser?.email ?: ""
        binding.tvUserEmail.text = email

        if (isCustomer) {
            // Giao diện NGƯỜI DÙNG — ẩn menu Admin
            binding.btnMenuTopping.visibility = View.GONE
            binding.dividerTopping.visibility = View.GONE
            binding.btnMenuVoucher.visibility = View.GONE
            binding.dividerVoucher.visibility = View.GONE

            binding.btnMenuFeedback.setOnClickListener {
                startActivity(Intent(this, FeedbackActivity::class.java))
            }

        } else {
            // Giao diện ADMIN
            binding.btnMenuTopping.visibility = View.VISIBLE
            binding.dividerTopping.visibility = View.VISIBLE
            binding.btnMenuVoucher.visibility = View.VISIBLE
            binding.dividerVoucher.visibility = View.VISIBLE

            binding.btnMenuTopping.setOnClickListener {
                startActivity(Intent(this, ToppingActivity::class.java))
            }

            binding.btnMenuVoucher.setOnClickListener {
                startActivity(Intent(this, VoucherActivity::class.java))
            }

            binding.btnMenuFeedback.setOnClickListener {
                startActivity(Intent(this, AdminFeedbackActivity::class.java))
            }
        }

        // Đổi mật khẩu dùng chung cho cả 2
        binding.btnMenuChangePassword.visibility = View.VISIBLE
        binding.dividerChangePassword.visibility = View.VISIBLE
        binding.btnMenuChangePassword.setOnClickListener {
            showChangePasswordDialog()
        }

        // Đăng xuất dùng chung cho cả 2
        binding.btnMenuLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun showChangePasswordDialog() {
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(50, 30, 50, 10)
        }

        val edtOldPassword = EditText(this).apply {
            hint = "Mật khẩu hiện tại"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val edtNewPassword = EditText(this).apply {
            hint = "Mật khẩu mới"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val edtConfirmPassword = EditText(this).apply {
            hint = "Xác nhận mật khẩu mới"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        layout.addView(edtOldPassword)
        layout.addView(edtNewPassword)
        layout.addView(edtConfirmPassword)

        AlertDialog.Builder(this)
            .setTitle("Đổi mật khẩu")
            .setView(layout)
            .setPositiveButton("Xác nhận") { _, _ ->
                val oldPass     = edtOldPassword.text.toString().trim()
                val newPass     = edtNewPassword.text.toString().trim()
                val confirmPass = edtConfirmPassword.text.toString().trim()

                if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                    Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (newPass.length < 6) {
                    Toast.makeText(this, "Mật khẩu mới phải có ít nhất 6 ký tự!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (newPass != confirmPass) {
                    Toast.makeText(this, "Mật khẩu xác nhận không khớp!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val user = FirebaseAuth.getInstance().currentUser ?: return@setPositiveButton
                val email = user.email ?: return@setPositiveButton

                val credential = EmailAuthProvider.getCredential(email, oldPass)
                user.reauthenticate(credential)
                    .addOnSuccessListener {
                        user.updatePassword(newPass)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener {
                                Toast.makeText(this, "Đổi mật khẩu thất bại: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Mật khẩu hiện tại không đúng!", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}