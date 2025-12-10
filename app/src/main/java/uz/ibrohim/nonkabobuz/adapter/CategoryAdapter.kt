package uz.ibrohim.nonkabobuz.adapter

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import uz.ibrohim.nonkabobuz.R
import uz.ibrohim.nonkabobuz.databinding.ItemCategoryBinding
import uz.ibrohim.nonkabobuz.item.CategoryItem

class CategoryAdapter(
    private val list: ArrayList<CategoryItem>,
    private val onClick: (CategoryItem) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.Vh>() {

    inner class Vh(private val binding: ItemCategoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun onBind(item: CategoryItem) = with(binding) {

            itemText.text = item.name
            itemImg.setImageResource(item.icon)

            if (item.selected) {
                catRelative.setBackgroundResource(R.drawable.bg_category_selected)
                imgCard.setCardBackgroundColor(Color.parseColor("#303446"))
                itemText.setTextColor(Color.WHITE)
            } else {
                catRelative.setBackgroundResource(R.drawable.bg_category_default)
                imgCard.setCardBackgroundColor(Color.parseColor("#f3f4f6"))
                itemText.setTextColor(Color.parseColor("#394050"))
            }

            itemView.setOnClickListener { onClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Vh(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Vh, position: Int) =
        holder.onBind(list[position])

    override fun getItemCount() = list.size

    @SuppressLint("NotifyDataSetChanged")
    fun selectCategory(id: Int) {
        list.forEach { it.selected = it.id == id }
        notifyDataSetChanged()
    }
}