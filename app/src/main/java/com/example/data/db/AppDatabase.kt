package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Product
import com.example.data.model.Review
import com.example.data.model.Order
import com.example.data.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Dao
interface ShopDao {
    // Product queries
    @Query("SELECT * FROM products ORDER BY id DESC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Int): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Update
    suspend fun updateProduct(product: Product)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: Int)

    // Review queries
    @Query("SELECT * FROM reviews ORDER BY timestamp DESC")
    fun getAllReviews(): Flow<List<Review>>

    @Query("SELECT * FROM reviews WHERE productId = :productId ORDER BY timestamp DESC")
    fun getReviewsForProduct(productId: Int): Flow<List<Review>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: Review)

    // Order queries
    @Query("SELECT * FROM orders ORDER BY timestamp DESC")
    fun getAllOrders(): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE customerPhone = :phone ORDER BY timestamp DESC")
    fun getOrdersForCustomer(phone: String): Flow<List<Order>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: Order): Long

    @Update
    suspend fun updateOrder(order: Order)

    // User queries
    @Query("SELECT * FROM users ORDER BY timestamp DESC")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)
}

@Database(entities = [Product::class, Review::class, Order::class, User::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shopDao(): ShopDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mobile_shop_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        prepopulateDb(database.shopDao())
                    }
                }
            }

            private suspend fun prepopulateDb(shopDao: ShopDao) {
                // Pre-seed some amazing mobile devices
                val initialProducts = listOf(
                    Product(
                        title = "Samsung Galaxy S24 Ultra",
                        brand = "Samsung",
                        price = 1199.99,
                        deliveryCharge = 15.00,
                        description = "Experience the peak of mobile innovation with Galaxy S24 Ultra. Powered by Galaxy AI, it offers an incredible 200MP camera, built-in S Pen, and an exceptionally bright 6.8-inch Dynamic AMOLED 2X display.",
                        specs = "RAM: 12GB | Storage: 512GB | Battery: 5000mAh | OS: Android 14 with One UI 6.1"
                    ),
                    Product(
                        title = "Google Pixel 9 Pro",
                        brand = "Google",
                        price = 999.00,
                        deliveryCharge = 12.00,
                        description = "The best of Google AI in a gorgeous phone. Armed with the Google Tensor G4 chip, stunning triple rear camera system, and Gemini Advanced integration, it's designed to bring you into the future.",
                        specs = "RAM: 16GB | Storage: 256GB | Battery: 4700mAh | OS: Android 14 with Pixel UI"
                    ),
                    Product(
                        title = "iPhone 15 Pro Max",
                        brand = "Apple",
                        price = 1199.00,
                        deliveryCharge = 20.00,
                        description = "Forged in titanium and featuring the groundbreaking A17 Pro chip, a customizable Action button, and the most powerful iPhone camera system ever with 5x telephoto capabilities.",
                        specs = "RAM: 8GB | Storage: 256GB | Battery: 4441mAh | OS: iOS 17"
                    ),
                    Product(
                        title = "OnePlus 12",
                        brand = "OnePlus",
                        price = 799.99,
                        deliveryCharge = 10.00,
                        description = "Fast, smooth, and styled to perfection. Packed with Snapdragon 8 Gen 3, a 4th Gen Hasselblad Camera, and dual-cell 100W SUPERVOOC charging that gets you to 100% in a blink.",
                        specs = "RAM: 16GB | Storage: 512GB | Battery: 5400mAh | OS: OxygenOS"
                    ),
                    Product(
                        title = "Xiaomi Redmi Note 13 Pro",
                        brand = "Xiaomi",
                        price = 329.99,
                        deliveryCharge = 8.50,
                        description = "Captivate your moments with a pristine 200MP ultra-clear camera. Accompanied by a jaw-dropping 1.5K 120Hz curved AMOLED screen, dual Dolby Atmos speakers, and 67W turbo charging.",
                        specs = "RAM: 8GB | Storage: 256GB | Battery: 5100mAh | OS: MIUI with HyperOS"
                    ),
                    Product(
                        title = "Ultra Fast 65W GaN Charger",
                        brand = "ChargeTech",
                        price = 39.99,
                        deliveryCharge = 5.00,
                        description = "Compact 3-port Gallium Nitride wall adapter capability. Safety certified with heat protection to fast charge your laptop, brand new phone, and earbuds simultaneously.",
                        specs = "Ports: 2x USB-C, 1x USB-A | Weight: 95g | Protection: Overcurrent & Overvoltage",
                        category = "Accessory"
                    ),
                    Product(
                        title = "Buds Studio Wireless ANC",
                        brand = "Acoustics",
                        price = 129.99,
                        deliveryCharge = 6.00,
                        description = "Dive into pristine high-definition sound with hybrid Active Noise Cancellation. Packed with smart sensors, touch controls, and 30 hours of total combined playback with case.",
                        specs = "ANC Depth: 40dB | Driver: 11mm | Bluetooth: 5.3 | Water Resistance: IPX4",
                        category = "Accessory"
                    )
                )

                for (p in initialProducts) {
                    val id = shopDao.insertProduct(p)
                    // Add a default pre-seed review for each product
                    shopDao.insertReview(
                        Review(
                            productId = id.toInt(),
                            username = "Alex Johnson",
                            rating = 5,
                            comment = "Absolutely incredible! Exceeded all expectations. Speed is blazing fast, and delivery was smooth."
                        )
                    )
                    shopDao.insertReview(
                        Review(
                            productId = id.toInt(),
                            username = "Sarah Miller",
                            rating = 4,
                            comment = "Very good product, works flawlessly for my daily tasks. High value and solid construction."
                        )
                    )
                }
            }
        }
    }
}
