package uz.ibrohim.nonkabobuz.item

data class CategoryItem(
    val id: Int,
    val name: String,
    val icon: Int,
    var selected: Boolean = false
)