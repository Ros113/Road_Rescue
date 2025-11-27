package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class OtpVerificationActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp_verification)

        val etOtp1 = findViewById<EditText>(R.id.etOtp1)
        val etOtp2 = findViewById<EditText>(R.id.etOtp2)
        val etOtp3 = findViewById<EditText>(R.id.etOtp3)
        val etOtp4 = findViewById<EditText>(R.id.etOtp4)
        val btnVerify = findViewById<Button>(R.id.btnVerify)
        val btnBack = findViewById<ImageView>(R.id.btnBack)

        btnBack.setOnClickListener { onBackPressed() }

        setupOtpMove(etOtp1, etOtp2)
        setupOtpMove(etOtp2, etOtp3)
        setupOtpMove(etOtp3, etOtp4)

        btnVerify.setOnClickListener {
            val otp = etOtp1.text.toString() +
                    etOtp2.text.toString() +
                    etOtp3.text.toString() +
                    etOtp4.text.toString()

            if (otp.length == 4) {
                startActivity(Intent(this, HomeActivity::class.java))
                finishAffinity()
            } else {
                etOtp1.error = "Enter valid OTP"
            }
        }
    }

    private fun setupOtpMove(current: EditText, next: EditText) {
        current.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (s?.length == 1) {
                    next.requestFocus()
                }
            }
        })
    }
}