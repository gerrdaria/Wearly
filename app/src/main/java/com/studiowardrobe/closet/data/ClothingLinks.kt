package com.studiowardrobe.closet.data

import android.net.Uri

object ClothingLinks {

    private val links = mapOf<Long, String>(
        1L to "",
        2L to "",
        3L to "",
        4L to "",
        5L to "",
        6L to "",
        7L to "",
        8L to "",
        9L to "",
        10L to "",
        11L to "",
        12L to "",
        13L to "",
        14L to "",
        15L to "",
        16L to "",
        17L to "",
        18L to "",
        19L to "",
        20L to "",
        21L to "",
        22L to "",
        23L to "",
        24L to "",
        25L to "",
        26L to "",
        27L to "",
        28L to "",
        29L to "",
        30L to ""
    )

    fun getDirectLink(id: Long): Uri? {

        val link = links[id]
            ?.takeIf { it.isNotBlank() }
            ?: return null

        val uri = Uri.parse(link)

        return uri.takeIf {
            it.scheme == "https" &&
                    !it.host.isNullOrBlank()
        }
    }

    fun getSearchLink(
        clothing: Clothing
    ): Uri {

        return Uri.parse(
            "https://www.google.com/search"
        ).buildUpon()
            .appendQueryParameter(
                "q",
                "${clothing.name} купить Казахстан"
            )
            .build()
    }
}