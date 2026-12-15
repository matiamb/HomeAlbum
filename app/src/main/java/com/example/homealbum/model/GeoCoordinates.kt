package com.example.homealbum.model

data class GeoCoordinates(
    val latitude: Double,
    val longitude: Double
){
    fun isValid(): Boolean {
        val isNullIsland = latitude == 0.0 && longitude == 0.0
        return !isNullIsland
    }
}