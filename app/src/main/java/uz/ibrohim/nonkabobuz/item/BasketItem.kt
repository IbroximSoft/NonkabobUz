package uz.ibrohim.nonkabobuz.item

data class BasketItem(
    val id: String = "",
    val name: String = "",
    val image: String = "",
    var amount: Int = 1,
    val categoryId: Int = 0,
    val price: Int = 0,          // one unit price (int so'm)
    var totalPrice: Int = 0,     // amount * price
    val warehouseAmount: Int = Int.MAX_VALUE,
    val warehouseId: String = "0"
)