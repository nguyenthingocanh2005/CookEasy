package com.android.cookeasy

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.android.cookeasy.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding // View binding
    private lateinit var auth: FirebaseAuth // Khởi tạo FirebaseAuth
    private var isPasswordVisible = false // Biến để theo dõi trạng thái hiển thị mật khẩu

    override fun onCreate(savedInstanceState: Bundle?) {
        // Gọi hàm onCreate của lớp cha
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Khởi tạo FirebaseAuth
        auth = FirebaseAuth.getInstance()

        // Xử lý sự kiện khi nhấn nút "Đăng ký"
        binding.tvBackToLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        binding.btnRegister.setOnClickListener {
            // Lấy dữ liệu từ các trường nhập liệu
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val fullName = binding.etFullName.text.toString().trim()

            // Kiểm tra xem các trường đã nhập đầy đủ chưa
            if (email.isEmpty() || password.isEmpty() || fullName.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Thực hiện đăng ký tài khoản bằng FirebaseAuth
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(fullName)
                            .build()

                        user?.updateProfile(profileUpdates)?.addOnCompleteListener {
                            val firestore = FirebaseFirestore.getInstance()
                            val uid = user?.uid ?: return@addOnCompleteListener
                            val userCode = generateUserCode()

                            val userData = hashMapOf(
                                "id" to userCode,
                                "name" to fullName,
                                "email" to email
                            )

                            firestore.collection("users").document(uid).set(userData)

                            // Gửi email xác minh
                            user.sendEmailVerification()
                                .addOnCompleteListener { verifyTask ->
                                    if (verifyTask.isSuccessful) {
                                        Toast.makeText(
                                            this,
                                            "Đăng ký thành công! Vui lòng xác minh email trước khi đăng nhập.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            this,
                                            "Không thể gửi email xác minh: ${verifyTask.exception?.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }

                                    auth.signOut()
                                    val intent = Intent(this, LoginActivity::class.java)
                                    intent.putExtra("email", email)
                                    startActivity(intent)
                                    finish()
                                }
                        }
                    } else {
                        Toast.makeText(this, "Đăng ký thất bại: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }

        // Toggle hiển thị mật khẩu
        binding.ivTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                // Hiển thị mật khẩu
                binding.etPassword.inputType = InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                binding.ivTogglePassword.setImageResource(R.drawable.ic_eye_on)
            } else {
                // Ẩn mật khẩu
                binding.etPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                binding.ivTogglePassword.setImageResource(R.drawable.ic_eye_off)
            }
            binding.etPassword.setSelection(binding.etPassword.text?.length ?: 0)
        }
    }

    // Hàm tạo mã người dùng ngẫu nhiên
    private fun generateUserCode(): String {
        val randomNumber = (1000000..9999999).random()
        return "@ce_$randomNumber"
    }
}
