package uz.ibrohim.nonkabobuz.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import uz.ibrohim.nonkabobuz.R
import uz.ibrohim.nonkabobuz.databinding.ItemProductBinding
import uz.ibrohim.nonkabobuz.item.ProductsItem
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

@SuppressLint("NotifyDataSetChanged")
class ProductAdapter(
    private val listener: OnProductClickListener
) : RecyclerView.Adapter<ProductAdapter.Vh>() {

    private val list = kotlin.collections.ArrayList<ProductsItem>()
    private val fullList = kotlin.collections.ArrayList<ProductsItem>()   // filter uchun

    inner class Vh(private val itemBinding: ItemProductBinding) :
        RecyclerView.ViewHolder(itemBinding.root) {

        @SuppressLint("SetTextI18n")
        fun onBind(item: ProductsItem) {
            itemBinding.apply {

                val formattedPrice = DecimalFormat("#,###").format(item.price.toInt())

                productName.text = item.name
                productPrice.text = formattedPrice.toString()

                Glide.with(itemView.context)
                    .load(item.image)
                    .centerCrop()
                    .placeholder(R.drawable.loading_image)
                    .into(productImg)

                cartAdd.setOnClickListener {
                    listener.onAddClick(item, adapterPosition)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Vh {
        return Vh(
            ItemProductBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: Vh, position: Int) {
        holder.onBind(list[position])
    }

    override fun getItemCount(): Int = list.size

    fun productData(newList: List<ProductsItem>) {
        list.clear()
        list.addAll(newList)

        fullList.clear()
        fullList.addAll(newList)

        notifyDataSetChanged()
    }

    fun filter(query: String) {
        list.clear()

        if (query.isEmpty()) {
            list.addAll(fullList)
        } else {
            val filtered = fullList.filter {
                it.name.contains(query, true)
            }
            list.addAll(filtered)
        }

        notifyDataSetChanged()
    }

    fun removeItem(position: Int) {
        list.removeAt(position)
        notifyItemRemoved(position)
        notifyItemRangeChanged(position, list.size)
    }

    interface OnProductClickListener {
        fun onAddClick(item: ProductsItem, position: Int)
    }
}