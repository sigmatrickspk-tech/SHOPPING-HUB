package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val brand: String,
    val price: Double,
    val deliveryCharge: Double,
    val description: String,
    val specs: String, // e.g., "Specs: 8GB RAM | 256GB Storage | 5000mAh Battery"
    val imageUrl: String = "", // Holds image URL or simple drawable key
    val isAvailable: Boolean = true,
    val category: String = "Mobile" // "Mobile", "Tablet", "Accessory", etc.
)

@Entity(tableName = "reviews")
data class Review(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val username: String,
    val rating: Int, // 1 to 5 stars
    val comment: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val productTitle: String,
    val productPrice: Double,
    val deliveryCharge: Double,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val paymentType: String, // e.g., "Cash on Delivery", "Online Payment"
    val orderStatus: String, // "Pending", "Dispatched", "Delivered", "Cancelled"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "users")
data class User(
    @PrimaryKey val phone: String, // Unique phone contact
    val username: String,
    val email: String,
    val timestamp: Long = System.currentTimeMillis()
)

