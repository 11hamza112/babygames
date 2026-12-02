package com.file.transfer.document.babygames

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform