package app.yougram.feature.chat.data

internal data class GiftOffer(
    val id: Long,
    val stars: Long,
    val sticker: StickerItem,
    val premium: Boolean,
    val availableAt: Int,
    val backdrop: GiftBackdrop? = null,
)

internal fun canPurchaseGift(stars: Long, userRemaining: Int?, totalRemaining: Int?): Boolean =
    stars > 0 && (userRemaining == null || userRemaining > 0) && (totalRemaining == null || totalRemaining > 0)
