package uz.ibrohim.nonkabobuz.item

data class ProductsItem(
    val id: String = "",
    val name: String = "",
    var price: String = "",
    val image: String = "",
    val categoryId: Int = 0,
    val warehouseId: String = "",
)