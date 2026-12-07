package com.studiowardrobe.closet.data

import android.net.Uri

object ClothingLinks {

    private val links = mapOf<Long, String>(
        1L to "https://www.lamoda.kz/p/mp002xw1q2yo/clothes-zarina-futbolka/",
        2L to "https://allgifts.kz/directory/t-shirt/63060.html",
        3L to "https://markformelle.kz/catalog/zhenshchinam/mf-life/bluzki/rubashki-bluzki-dlinnyy-rukav/122976-135856-1050/",
        4L to "https://www.sumochka.com/catalog/odezhda_for_women/emka/116350.html",
        5L to "https://aliexpress.ru/item/1005007032253546.html?sku_id=12000039158410580",
        6L to "https://global.wildberries.ru/catalog/231996400/detail.aspx",
        7L to "https://global.wildberries.ru/catalog/1870365834/detail.aspx",
        8L to "https://global.wildberries.ru/catalog/674985097/detail.aspx",
        9L to "https://global.wildberries.ru/catalog/165788830/detail.aspx",
        10L to "https://www.temu.com/goods.html?goods_id=601101427791949&sku_id=17599802009680",
        11L to "https://www.temu.com/goods.html?goods_id=601105049987059&spec_id=16085",
        12L to "https://www.temu.com/goods.html?goods_id=606315581642860&spec_id=3002",
        13L to "https://www.temu.com/goods.html?goods_id=601099810636748&spec_id=16068",
        14L to "https://www.temu.com/goods.html?goods_id=606176716652931&spec_id=2001",
        15L to "https://www.temu.com/goods.html?goods_id=606608276980139&spec_id=3002",
        16L to "https://www.temu.com/goods.html?goods_id=606864330828355&spec_id=15071",
        17L to "https://www.temu.com/goods.html?goods_id=601099677022297&spec_id=3002",
        18L to "https://www.temu.com/goods.html?goods_id=606753634799594&spec_id=16101",
        19L to "https://www.temu.com/goods.html?goods_id=606511589901739&spec_id=16057",
        20L to "https://ozon.kz/product/plashch-trench-zhenskiy-dlinnyy-demisezonnyy-s-poyasom-dlya-goroda-i-ofisa-klassicheskiy-dvubortnyy-5859905939/",
        21L to "https://www.temu.com/goods.html?goods_id=607107197817118&spec_id=3002",
        22L to "https://www.temu.com/goods.html?goods_id=601104553288110&spec_id=15071",
        23L to "https://adidas.kz/krossovki-court-platform-sportswear-gv9000",
        24L to "https://ozon.kz/t/loNPcFK",
        25L to "https://ozon.kz/t/69otV18",
        26L to "https://ozon.kz/t/bmUFjLJ",
        27L to "https://l.kaspi.kz/shop/5HPFoSZAnpGusto",
        28L to "https://www.temu.com/goods.html?goods_id=601103585493542&sku_id=17610558784897",
        29L to "https://www.temu.com/goods.html?goods_id=606712631269974&sku_id=118444460649814",
        30L to "https://www.temu.com/goods.html?goods_id=601099557074025"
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