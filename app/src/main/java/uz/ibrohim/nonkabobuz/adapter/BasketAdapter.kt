package uz.ibrohim.nonkabobuz.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import uz.ibrohim.nonkabobuz.R
import uz.ibrohim.nonkabobuz.databinding.ItemBasketBinding
import uz.ibrohim.nonkabobuz.item.BasketItem
import java.text.DecimalFormat

@SuppressLint("NotifyDataSetChanged")
class BasketAdapter(
    private val listener: OnProductClickListener
) : RecyclerView.Adapter<BasketAdapter.Vh>() {

    private val list = ArrayList<BasketItem>()

    inner class Vh(private val itemBinding: ItemBasketBinding) :
        RecyclerView.ViewHolder(itemBinding.root) {

        @SuppressLint("SetTextI18n")
        fun onBind(item: BasketItem) {
            itemBinding.apply {

                val formattedPrice = DecimalFormat("#,###").format(item.totalPrice.toInt())

                basketName.text = item.name
                basketPrice.text = formattedPrice.toString()
                basketAmount.text = item.amount.toString()

                Glide.with(itemView.context)
                    .load(item.image)
                    .centerCrop()
                    .placeholder(R.drawable.loading_image)
                    .into(basketImg)

                basketClear.setOnClickListener {
                    listener.onClearClick(item, bindingAdapterPosition)
                }

                basketMinus.setOnClickListener {
                    listener.onMinusClick(item, bindingAdapterPosition)
                }

                basketPlus.setOnClickListener {
                    listener.onPlusClick(item, bindingAdapterPosition)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Vh {
        return Vh(
            ItemBasketBinding.inflate(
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

    fun productData(newList: List<BasketItem>) {
        list.clear()
        list.addAll(newList)

        notifyDataSetChanged()
    }

    fun removeItem(position: Int) {
        list.removeAt(position)
        notifyItemRemoved(position)
        notifyItemRangeChanged(position, list.size)
    }

    interface OnProductClickListener {
        fun onMinusClick(item: BasketItem, position: Int)
        fun onPlusClick(item: BasketItem, position: Int)
        fun onClearClick(item: BasketItem, position: Int)
    }
}