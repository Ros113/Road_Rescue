package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var btnSkip: Button
    private lateinit var btnNext: Button
    private lateinit var btnGetStarted: Button
    private lateinit var indicatorsContainer: LinearLayout
    private lateinit var indicators: Array<View>

    private val onboardingAdapter = OnboardingAdapter(3)
    private val autoSlideHandler = Handler(Looper.getMainLooper())
    private var currentPage = 0
    private val autoSlideDelay: Long = 3000 // 3 seconds per screen
    private var isAutoSliding = true

    private val autoSlideRunnable = object : Runnable {
        override fun run() {
            if (isAutoSliding) {
                if (currentPage < 2) {
                    currentPage++
                    viewPager.currentItem = currentPage
                    autoSlideHandler.postDelayed(this, autoSlideDelay)
                } else {
                    // Stop auto-sliding when reached last page
                    stopAutoSlide()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        try {
            initializeViews()
            setupViewPager()
            setupClickListeners()
            startAutoSlide()
        } catch (e: Exception) {
            e.printStackTrace()
            // If onboarding fails, go directly to login
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun initializeViews() {
        try {
            viewPager = findViewById(R.id.viewPager) ?: throw Exception("ViewPager not found")
            btnSkip = findViewById(R.id.btnSkip) ?: throw Exception("btnSkip not found")
            btnNext = findViewById(R.id.btnNext) ?: throw Exception("btnNext not found")
            btnGetStarted = findViewById(R.id.btnGetStarted) ?: throw Exception("btnGetStarted not found")
            indicatorsContainer = findViewById(R.id.indicatorsContainer) ?: throw Exception("indicatorsContainer not found")

            indicators = arrayOf(
                findViewById(R.id.indicator1) ?: throw Exception("indicator1 not found"),
                findViewById(R.id.indicator2) ?: throw Exception("indicator2 not found"),
                findViewById(R.id.indicator3) ?: throw Exception("indicator3 not found")
            )
        } catch (e: Exception) {
            android.util.Log.e("OnboardingActivity", "Error initializing views: ${e.message}", e)
            throw e
        }
    }

    private fun setupViewPager() {
        viewPager.adapter = onboardingAdapter

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                currentPage = position
                updateIndicators(position)
                updateButtonVisibility(position)
            }

            override fun onPageScrollStateChanged(state: Int) {
                when (state) {
                    ViewPager2.SCROLL_STATE_DRAGGING -> {
                        // User is manually scrolling - pause auto slide
                        pauseAutoSlide()
                    }
                    ViewPager2.SCROLL_STATE_IDLE -> {
                        // User stopped scrolling - resume auto slide after delay
                        resumeAutoSlideAfterDelay()
                    }
                }
            }
        })
    }

    private fun setupClickListeners() {
        btnSkip.setOnClickListener {
            navigateToLogin()
        }

        btnNext.setOnClickListener {
            if (viewPager.currentItem < 2) {
                viewPager.currentItem = viewPager.currentItem + 1
            }
        }

        btnGetStarted.setOnClickListener {
            navigateToLogin()
        }
    }

    private fun updateIndicators(position: Int) {
        for (i in indicators.indices) {
            indicators[i].background = getDrawable(
                if (i == position) R.drawable.indicator_active else R.drawable.indicator_inactive
            )
        }
    }

    private fun updateButtonVisibility(position: Int) {
        when (position) {
            0, 1 -> {
                // First two screens
                btnNext.visibility = View.VISIBLE
                btnGetStarted.visibility = View.GONE
                btnSkip.visibility = View.VISIBLE
            }
            2 -> {
                // Last screen
                btnNext.visibility = View.GONE
                btnGetStarted.visibility = View.VISIBLE
                btnSkip.visibility = View.GONE
            }
        }
    }

    private fun startAutoSlide() {
        isAutoSliding = true
        autoSlideHandler.postDelayed(autoSlideRunnable, autoSlideDelay)
    }

    private fun stopAutoSlide() {
        isAutoSliding = false
        autoSlideHandler.removeCallbacks(autoSlideRunnable)
    }

    private fun pauseAutoSlide() {
        isAutoSliding = false
        autoSlideHandler.removeCallbacks(autoSlideRunnable)
    }

    private fun resumeAutoSlideAfterDelay() {
        autoSlideHandler.postDelayed({
            if (!isAutoSliding && currentPage < 2) {
                startAutoSlide()
            }
        }, autoSlideDelay)
    }

    private fun navigateToLogin() {
        stopAutoSlide()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAutoSlide()
    }

    override fun onPause() {
        super.onPause()
        pauseAutoSlide()
    }

    override fun onResume() {
        super.onResume()
        if (currentPage < 2) {
            startAutoSlide()
        }
    }

    private inner class OnboardingAdapter(private val itemCount: Int) :
        RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OnboardingViewHolder {
            val view = when (viewType) {
                0 -> layoutInflater.inflate(R.layout.onboarding_screen1, parent, false)
                1 -> layoutInflater.inflate(R.layout.onboarding_screen2, parent, false)
                else -> layoutInflater.inflate(R.layout.onboarding_screen3, parent, false)
            }
            return OnboardingViewHolder(view)
        }

        override fun onBindViewHolder(holder: OnboardingViewHolder, position: Int) {
            // No binding needed as layouts are static
        }

        override fun getItemCount(): Int = itemCount

        override fun getItemViewType(position: Int): Int = position

        inner class OnboardingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)
    }
}