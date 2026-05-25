package com.example.data.repository

import com.example.data.db.ShopDao
import com.example.data.model.Product
import com.example.data.model.Review
import com.example.data.model.Order
import com.example.data.model.User
import kotlinx.coroutines.flow.Flow

class ShopRepository(private val shopDao: ShopDao) {

    val allProducts: Flow<List<Product>> = shopDao.getAllProducts()

    suspend fun getProductById(id: Int): Product? {
        return shopDao.getProductById(id)
    }

    suspend fun addProduct(product: Product): Long {
        return shopDao.insertProduct(product)
    }

    suspend fun updateProduct(product: Product) {
        shopDao.updateProduct(product)
    }

    suspend fun deleteProductById(id: Int) {
        shopDao.deleteProductById(id)
    }

    val allReviews: Flow<List<Review>> = shopDao.getAllReviews()

    fun getReviewsForProduct(productId: Int): Flow<List<Review>> {
        return shopDao.getReviewsForProduct(productId)
    }

    suspend fun addReview(review: Review) {
        shopDao.insertReview(review)
    }

    val allOrders: Flow<List<Order>> = shopDao.getAllOrders()

    fun getOrdersForCustomer(phone: String): Flow<List<Order>> {
        return shopDao.getOrdersForCustomer(phone)
    }

    suspend fun placeOrder(order: Order): Long {
        return shopDao.insertOrder(order)
    }

    suspend fun updateOrder(order: Order) {
        shopDao.updateOrder(order)
    }

    val allUsers: Flow<List<User>> = shopDao.getAllUsers()

    suspend fun getUserByPhone(phone: String): User? {
        return shopDao.getUserByPhone(phone)
    }

    suspend fun registerUser(user: User) {
        shopDao.insertUser(user)
    }
}
