package com.blogtest.qa.data

data class Article(
    val id: Int,
    val title: String,
    val snippet: String,
    val date: String,
    var likes: Int = 0,
    var commentsCount: Int = 0
)
