package com.android.cookeasy

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.appcompat.app.AlertDialog

class MainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var imgHeaderAvatar: ImageView
    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var fabAddRecipe: FloatingActionButton
    private lateinit var notificationDot: View
    private lateinit var viewPager: ViewPager2
    private val GALLERY_REQUEST_CODE = 2002

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //Thiết lập layout cho mainactivity
        setContentView(R.layout.activity_main)

        //Nếu người dùng chưa đăng nhập -> chuyển sang LoginActivity
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setupViews()
        setupNavigationDrawer()
        setupViewPager()
        setupBottomNavigation()

        findViewById<ImageButton>(R.id.btnNotification).setOnClickListener {
            startActivity(Intent(this, NotificationActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        //gọi Firebase để kiểm tra có thông báo chưa đọc không
        checkUnreadNotifications()

        // Kiểm tra xem giá trị navigateTo có tồn tại không
        val destination = intent?.getStringExtra("navigateTo")

        // Nếu có giá trị navigateTo, chọn tab tương ứng
        if (destination != null) {
            when (destination) {
                "home" -> bottomNavigation.selectedItemId = R.id.nav_home
                "ai" -> bottomNavigation.selectedItemId = R.id.nav_ai
                "storage" -> bottomNavigation.selectedItemId = R.id.nav_storage
            }
        }

        // Xóa giá trị "navigateTo" để tránh việc sử dụng lại trong lần tiếp theo
        intent?.removeExtra("navigateTo")
    }

    private fun setupViews() {
        //tìm view trong layout theo id và gán vào biến
        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        imgHeaderAvatar = findViewById(R.id.imgHeaderAvatar)
        bottomNavigation = findViewById(R.id.bottomNavigation)
        fabAddRecipe = findViewById(R.id.fabAddRecipe)
        viewPager = findViewById(R.id.viewPager)

        val headerRoot = findViewById<LinearLayout>(R.id.headerSearchWrapper)
        //ẩn chấm thông báo khi khởi động
        notificationDot = headerRoot.findViewById(R.id.notificationDot)
        notificationDot.visibility = View.GONE

        val user = FirebaseAuth.getInstance().currentUser
        user?.photoUrl?.let { url ->
            Glide.with(this).load(url).circleCrop().into(imgHeaderAvatar)
        } ?: run {
            imgHeaderAvatar.setImageResource(R.drawable.ic_person)
        }

        //Nhấn vào ảnh đại diện sẽ mở Drawer Navigation
        imgHeaderAvatar.setOnClickListener {
            drawerLayout.openDrawer(navigationView)
        }

        fabAddRecipe.setOnClickListener {
            startActivity(Intent(this, UploadRecipeActivity::class.java))
        }

        //Nhấn vào ô tìm kiếm giả lập sẽ mở SearchActivity
        val etSearchFake = headerRoot.findViewById<View>(R.id.etSearchFake)
        etSearchFake.setOnClickListener {
            val intent = Intent(this, SearchActivity::class.java)
            startActivity(intent)
        }

        val header = navigationView.getHeaderView(0)
        bindUserHeader(header)

        //Sự kiện mở camera
        val btnAI = headerRoot.findViewById<ImageView>(R.id.btnAICamera)

        btnAI.setOnClickListener {
            startActivity(Intent(this, CameraActivity::class.java))
        }
    }

    //xử lý sự kiện khi người dùng chọn mục menu Drawer
    private fun setupNavigationDrawer() {
        navigationView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_profile -> startActivity(Intent(this, ProfileActivity::class.java))
                R.id.nav_notifications -> startActivity(
                    Intent(
                        this,
                        NotificationActivity::class.java
                    )
                )

                R.id.nav_stats -> showToast("Thống kê bếp")
                R.id.nav_recent -> startActivity(Intent(this, RecentDishesActivity::class.java))
                R.id.nav_premium -> startActivity(Intent(this, PremiumActivity::class.java))
                R.id.nav_challenges -> showToast("Thử thách")
                R.id.nav_settings -> startActivity(Intent(this, SettingsActivity::class.java))
                R.id.nav_faq -> showToast("FAQ")
                R.id.nav_feedback -> {
                    // Hiển thị Toast
                    showToast("Phản hồi")

                    // Tạo đường dẫn mở Google Form
                    val url = "https://forms.gle/GTySkfTXgYcmmnwk7"

                    // Tạo Intent để mở đường dẫn
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))

                    // Kiểm tra nếu có ứng dụng phù hợp để mở URL
                    startActivity(intent)  // Mở Google Form trong trình duyệt
                }
            }
            drawerLayout.closeDrawer(navigationView)
            true
        }
    }

    //Gọi hàm cấu hình viewPager (3 fragment)
    private fun setupViewPager() {
        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = 3

            override fun createFragment(position: Int): Fragment {
                return when (position) {
                    0 -> HomeFragment()
                    1 -> AIFragment()
                    2 -> StorageFragment()
                    else -> HomeFragment()
                }
            }
        }

        //tắt khả năng vuốt qua lại giữa các tab -> chỉ chuyển qua BottomNagivition
        viewPager.isUserInputEnabled = false
    }

    //Thiết lập listener khi người dùng chọn item ở BottomNavigationView
    private fun setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) { //itemId là id của menu item trong file menu_bottom_navigation.xml
                R.id.nav_home -> {
                    setHeaderVisibility(true)
                    viewPager.currentItem =
                        0 //Gán currentItem cho ViewPager để chuyển sang fragment tương ứng
                    true
                }

                R.id.nav_ai -> {
                    setHeaderVisibility(false)
                    viewPager.currentItem = 1
                    true
                }

                R.id.nav_storage -> {
                    setHeaderVisibility(true)
                    viewPager.currentItem = 2
                    true
                }

                else -> false
            }
        }
    }

    private fun setHeaderVisibility(show: Boolean) {
        findViewById<View>(R.id.headerSearchWrapper).isVisible = show
        if (show) fabAddRecipe.show() else fabAddRecipe.hide()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun bindUserHeader(header: View) {
        val imgAvatar = header.findViewById<ImageView>(R.id.imgAvatar)
        val tvUsername = header.findViewById<TextView>(R.id.tvUsername)
        val tvHandle = header.findViewById<TextView>(R.id.tvHandle)
        val tvUserId = header.findViewById<TextView>(R.id.tvUserId)

        val user = FirebaseAuth.getInstance().currentUser
        val displayName = user?.displayName ?: "Ẩn danh"
        val email = user?.email ?: "Không rõ"
        val uid = user?.uid ?: return

        tvUsername.text = displayName
        tvHandle.text = email
        tvUserId.text = "ID: Đang tải..."

        // Load avatar
        val photoUrl = user.photoUrl
        if (photoUrl != null) {
            Glide.with(this)
                .load(photoUrl)
                .placeholder(R.drawable.ic_person)
                .circleCrop()
                .into(imgAvatar)
        } else {
            imgAvatar.setImageResource(R.drawable.ic_person)
            imgAvatar.setColorFilter(ContextCompat.getColor(this, android.R.color.white))
        }

        // Truy vấn Firestore để lấy id người dùng
        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val customId = document.getString("id") ?: "Không rõ"
                    tvUserId.text = "ID: $customId"
                } else {
                    tvUserId.text = "ID: Không tìm thấy"
                }
            }
            .addOnFailureListener {
                tvUserId.text = "ID: Lỗi tải"
            }
    }

    // Kiểm tra thông báo chưa đọc
    private fun checkUnreadNotifications() {
        //lấy id từ người dùng hiện tại
        val currentUser = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()

        //truy vấn thông báo của người dùng hiện tại -> hiển thị notificationDot (nếu có)
        db.collection("users")
            .document(currentUser.uid)
            .collection("notifications")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .addOnSuccessListener { documents ->
                val hasUnread = documents.any { it.getBoolean("isRead") != true }
                notificationDot.visibility = if (hasUnread) View.VISIBLE else View.GONE
            }
            .addOnFailureListener {
                notificationDot.visibility = View.GONE
            }
    }
}
