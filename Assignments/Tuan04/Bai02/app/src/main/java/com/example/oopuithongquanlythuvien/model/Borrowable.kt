package com.example.oopuithongquanlythuvien.model

// Trừu tượng: Định nghĩa hành vi chung cho các tài liệu có thể mượn/trả
interface Borrowable {
    fun borrow(): Boolean
    fun returnItem(): Boolean
    fun isAvailable(): Boolean
}

