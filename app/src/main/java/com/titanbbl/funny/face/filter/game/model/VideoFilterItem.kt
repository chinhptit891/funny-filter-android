package com.titanbbl.funny.face.filter.game.model

/**
 * Model UI của một video filter mẫu trên Home.
 * Dữ liệu lấy từ API CDN, URL video đã được ghép sẵn để ExoPlayer phát.
 */
data class VideoFilterItem(
    val id: Int,
    val rank: Int,
    val videoUrl: String,
    val accessKey: String,
    val likes: String,
    val views: String,
    val shares: String,
    val category: String,
    val filterName: String
)
