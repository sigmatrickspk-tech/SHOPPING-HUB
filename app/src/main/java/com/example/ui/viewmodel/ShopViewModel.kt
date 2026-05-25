package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Product
import com.example.data.model.Review
import com.example.data.model.Order
import com.example.data.model.User
import com.example.data.repository.ShopRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class NavigationState {
    object UserCatalog : NavigationState()
    data class UserProductDetails(val productId: Int) : NavigationState()
    data class UserCheckout(val productId: Int) : NavigationState()
    object UserOrders : NavigationState()

    object AdminDashboard : NavigationState()
    data class AdminAddEditProduct(val productId: Int?) : NavigationState()
    object AdminOrders : NavigationState()
    object AdminSalesHistory : NavigationState()
    object AdminUsers : NavigationState()
}

class ShopViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ShopRepository
    private val sharedPrefs = application.getSharedPreferences("shop_prefs", Context.MODE_PRIVATE)

    // Mode: "USER" or "ADMIN"
    val appMode = MutableStateFlow("USER")

    // State navigation tree
    val navigationState = MutableStateFlow<NavigationState>(NavigationState.UserCatalog)

    // Products Flow
    val allProducts: StateFlow<List<Product>>

    // Search and Filters
    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("All")
    val selectedBrand = MutableStateFlow("All")

    // Reactive list of products filtered by brand, category, and search query
    val filteredProducts: StateFlow<List<Product>>

    // Brand lists for filters
    val allBrands: StateFlow<List<String>>

    // All reviews for metrics or specific products
    val allReviews: StateFlow<List<Review>>

    // Orders Flow
    val allOrders: StateFlow<List<Order>>

    // Saved customer phone to auto-track orders
    val savedCustomerPhone = MutableStateFlow("")

    // Logged-in customer username & email
    val currentUserUsername = MutableStateFlow("")
    val currentUserEmail = MutableStateFlow("")

    // List of registered platform users (accessible by Admin)
    val allUsers: StateFlow<List<User>>

    // List of orders filtered for the specific logged-in user phone
    val customerOrders: StateFlow<List<Order>>

    init {
        val database = AppDatabase.getDatabase(application, viewModelScope)
        repository = ShopRepository(database.shopDao())

        allProducts = repository.allProducts.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allReviews = repository.allReviews.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allOrders = repository.allOrders.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allUsers = repository.allUsers.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Read saved phone on start
        val savedPhone = sharedPrefs.getString("customer_phone", "") ?: ""
        savedCustomerPhone.value = savedPhone
        currentUserUsername.value = sharedPrefs.getString("customer_username", "") ?: ""
        currentUserEmail.value = sharedPrefs.getString("customer_email", "") ?: ""

        // Reactive customer orders depending on input phone
        customerOrders = savedCustomerPhone.flatMapLatest { phone ->
            if (phone.isBlank()) {
                flowOf(emptyList())
            } else {
                repository.getOrdersForCustomer(phone)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Brands lookup
        allBrands = allProducts.map { products ->
            listOf("All") + products.map { it.brand }.distinct().sorted()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = listOf("All")
        )

        // Composed filters
        filteredProducts = combine(
            allProducts,
            searchQuery,
            selectedCategory,
            selectedBrand
        ) { products, query, cat, brand ->
            products.filter { p ->
                val matchesQuery = p.title.contains(query, ignoreCase = true) ||
                        p.description.contains(query, ignoreCase = true) ||
                        p.brand.contains(query, ignoreCase = true)
                val matchesCategory = (cat == "All") || p.category == cat
                val matchesBrand = (brand == "All") || p.brand == brand
                matchesQuery && matchesCategory && matchesBrand
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // User session - phone saving
    fun savePhone(phone: String) {
        sharedPrefs.edit().putString("customer_phone", phone).apply()
        savedCustomerPhone.value = phone
    }

    fun joinUser(username: String, email: String, phone: String) {
        viewModelScope.launch {
            val newUser = User(phone = phone, username = username, email = email)
            repository.registerUser(newUser)
            sharedPrefs.edit().apply {
                putString("customer_phone", phone)
                putString("customer_username", username)
                putString("customer_email", email)
            }.apply()
            savedCustomerPhone.value = phone
            currentUserUsername.value = username
            currentUserEmail.value = email
        }
    }

    fun clearSavedPhone() {
        sharedPrefs.edit().apply {
            remove("customer_phone")
            remove("customer_username")
            remove("customer_email")
        }.apply()
        savedCustomerPhone.value = ""
        currentUserUsername.value = ""
        currentUserEmail.value = ""
    }

    // Navigation utilities
    fun navigateTo(state: NavigationState) {
        navigationState.value = state
    }

    fun navigateBack() {
        val current = navigationState.value
        when (current) {
            is NavigationState.UserProductDetails -> navigateTo(NavigationState.UserCatalog)
            is NavigationState.UserCheckout -> navigateTo(NavigationState.UserProductDetails(current.productId))
            is NavigationState.UserOrders -> navigateTo(NavigationState.UserCatalog)
            is NavigationState.AdminAddEditProduct -> navigateTo(NavigationState.AdminDashboard)
            is NavigationState.AdminOrders -> navigateTo(NavigationState.AdminDashboard)
            is NavigationState.AdminSalesHistory -> navigateTo(NavigationState.AdminDashboard)
            is NavigationState.AdminUsers -> navigateTo(NavigationState.AdminDashboard)
            else -> navigateTo(NavigationState.UserCatalog)
        }
    }

    // Review helper
    fun getProductReviews(productId: Int): Flow<List<Review>> {
        return repository.getReviewsForProduct(productId)
    }

    fun submitReview(productId: Int, username: String, rating: Int, comment: String) {
        viewModelScope.launch {
            repository.addReview(
                Review(
                    productId = productId,
                    username = username.ifBlank { "Anonymous" },
                    rating = rating.coerceIn(1, 5),
                    comment = comment
                )
            )
        }
    }

    // Buy/Checkout helper
    fun checkoutOrder(
        productId: Int,
        title: String,
        price: Double,
        delivery: Double,
        name: String,
        phone: String,
        address: String,
        paymentType: String,
        onSuccess: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val order = Order(
                productId = productId,
                productTitle = title,
                productPrice = price,
                deliveryCharge = delivery,
                customerName = name,
                customerPhone = phone,
                customerAddress = address,
                paymentType = paymentType,
                orderStatus = "Pending"
            )
            // Save/auto-register user if not joined
            if (currentUserUsername.value.isBlank()) {
                joinUser(name, "${name.lowercase().replace(" ", "")}@example.com", phone)
            } else {
                savePhone(phone)
            }
            val orderId = repository.placeOrder(order)
            onSuccess(orderId)
        }
    }

    // Product Admin operations
    fun addProduct(
        title: String,
        brand: String,
        price: Double,
        deliveryCharge: Double,
        description: String,
        specs: String,
        category: String
    ) {
        viewModelScope.launch {
            repository.addProduct(
                Product(
                    title = title,
                    brand = brand,
                    price = price,
                    deliveryCharge = deliveryCharge,
                    description = description,
                    specs = specs,
                    category = category
                )
            )
        }
    }

    fun updateProduct(
        id: Int,
        title: String,
        brand: String,
        price: Double,
        deliveryCharge: Double,
        description: String,
        specs: String,
        category: String,
        isAvailable: Boolean = true
    ) {
        viewModelScope.launch {
            repository.updateProduct(
                Product(
                    id = id,
                    title = title,
                    brand = brand,
                    price = price,
                    deliveryCharge = deliveryCharge,
                    description = description,
                    specs = specs,
                    category = category,
                    isAvailable = isAvailable
                )
            )
        }
    }

    fun deleteProduct(id: Int) {
        viewModelScope.launch {
            repository.deleteProductById(id)
        }
    }

    // Order state transitions for Admin panels
    fun updateOrderStatus(orderId: Int, newStatus: String) {
        viewModelScope.launch {
            val order = allOrders.value.find { it.id == orderId }
            if (order != null) {
                repository.updateOrder(order.copy(orderStatus = newStatus))
            }
        }
    }
}
