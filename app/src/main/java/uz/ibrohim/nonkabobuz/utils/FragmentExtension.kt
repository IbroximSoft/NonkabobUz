package uz.ibrohim.nonkabobuz.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import es.dmoral.toasty.Toasty
import uz.ibrohim.nonkabobuz.item.CategoryItem
import uz.ibrohim.nonkabobuz.GridSpacingItemDecoration
import uz.ibrohim.nonkabobuz.R
import java.text.SimpleDateFormat
import java.util.Date

fun Fragment.warningToast(text: String) {
    Toasty.warning(requireContext(), text, Toasty.LENGTH_SHORT, true).show()
}

fun Fragment.errorToast(text: String) {
    Toasty.error(requireContext(), text, Toasty.LENGTH_SHORT, true).show()
}

fun Fragment.successToast(text: String) {
    Toasty.success(requireContext(), text, Toasty.LENGTH_SHORT, true).show()
}

fun warningToast(context: Context, text: String) {
    Toasty.warning(context, text, Toasty.LENGTH_SHORT, true).show()
}

fun errorToast(context: Context, text: String) {
    Toasty.error(context, text, Toasty.LENGTH_SHORT, true).show()
}

fun successToast(context: Context, text: String) {
    Toasty.success(context, text, Toasty.LENGTH_SHORT, true).show()
}

@SuppressLint("SimpleDateFormat")
fun todayDate(): String {
    val currentDate: String
    val simpleDate = SimpleDateFormat("dd.MM.yyyy")
    currentDate = simpleDate.format(Date())
    return currentDate
}

fun categoryData(): ArrayList<CategoryItem> {
    return arrayListOf(
        CategoryItem(
            id = 1,
            name = "Ichimliklar",
            icon = R.drawable.ic_drink
        ),
        CategoryItem(
            id = 2,
            name = "Fast Food",
            icon = R.drawable.ic_burger
        ),
        CategoryItem(
            id = 3,
            name = "Shirinliklar",
            icon = R.drawable.ic_dessert
        )
    )
}

fun setupAutoFitGrid(context: Context, resources: Resources, rv: RecyclerView, itemWidthDp: Int) {
    val displayMetrics = resources.displayMetrics
    val screenWidthDp = displayMetrics.widthPixels / displayMetrics.density

    val spanCount = (screenWidthDp / itemWidthDp)
        .toInt()
        .coerceAtLeast(1)

    val layoutManager = GridLayoutManager(context, spanCount)
    rv.layoutManager = layoutManager

    val spacingPx = (12 * displayMetrics.density).toInt()

    if (rv.itemDecorationCount > 0) {
        rv.removeItemDecorationAt(0)
    }

    rv.addItemDecoration(
        GridSpacingItemDecoration(
            spanCount = spanCount,
            spacing = spacingPx,
            includeEdge = true
        )
    )

    rv.clipToPadding = false
    rv.setPadding(spacingPx, spacingPx, spacingPx, spacingPx)
}