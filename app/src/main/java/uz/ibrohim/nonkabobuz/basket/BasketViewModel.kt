package uz.ibrohim.nonkabobuz.basket

// BasketViewModel.kt

import android.util.Log
import android.widget.Toast
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Transaction
import uz.ibrohim.nonkabobuz.App
import uz.ibrohim.nonkabobuz.item.BasketItem
import uz.ibrohim.nonkabobuz.item.ProductsItem
import uz.ibrohim.nonkabobuz.utils.errorToast
import uz.ibrohim.nonkabobuz.utils.warningToast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

class BasketViewModel : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()

    // Savat
    private val _basketList = MutableLiveData<List<BasketItem>>(emptyList())
    val basketList: LiveData<List<BasketItem>> get() = _basketList

    // Umumiy summa (so'm int)
    private val _totalPrice = MutableLiveData(0)
    val totalPrice: LiveData<Int> get() = _totalPrice

    // Warehouse cache: key = warehouseId, value = available amount (int)
    private val warehouseCache = mutableMapOf<String, Int>()

    // ----- CACHE yuklash -----
    fun loadWarehouseData(onLoaded: (() -> Unit)? = null) {
        firestore.collection("nonkabob_warehouse")
            .get()
            .addOnSuccessListener { snapshot ->
                warehouseCache.clear()
                for (doc in snapshot.documents) {
                    val id = doc.id
                    val amount = doc.getString("amount")?.toIntOrNull() ?: 0
                    warehouseCache[id] = amount
                }
                Log.d("WAREHOUSE", "Loaded cache: $warehouseCache")
                onLoaded?.invoke()
            }
            .addOnFailureListener { e ->
                Log.w("WAREHOUSE", "load failed: ${e.message}")
                onLoaded?.invoke()
            }
    }

    // ----- MAHSULOT QO'SHISH -----
    fun addProduct(product: ProductsItem) {
        val warehouseId = product.warehouseId

        // agar warehouseId == "0" yoki cache'da yo'q bo'lsa — cheksiz (Int.MAX_VALUE)
        if (warehouseId == "0" || !warehouseCache.containsKey(warehouseId)) {
            addToBasket(product, Int.MAX_VALUE)
            return
        }

        val available = warehouseCache[warehouseId] ?: 0
        if (available <= 0) {
            errorToast(App.ctx,"Mahsulot omborda mavjud emas")
            return
        }

        addToBasket(product, available)
    }

    private fun addToBasket(p: ProductsItem, warehouseAmount: Int) {
        val current = _basketList.value!!.toMutableList()
        val existing = current.find { it.id == p.id }

        val unitPrice = p.price.toIntOrNull() ?: 0

        if (existing == null) {
            current.add(
                BasketItem(
                    id = p.id,
                    name = p.name,
                    image = p.image,
                    amount = 1,
                    categoryId = p.categoryId,
                    price = unitPrice,
                    totalPrice = unitPrice,
                    warehouseAmount = warehouseAmount,
                    warehouseId = p.warehouseId
                )
            )
        } else {
            if (existing.amount >= existing.warehouseAmount) {
                warningToast(App.ctx,"Mahsulot yetarli emas")
                return
            }
            existing.amount += 1
            existing.totalPrice = existing.amount * existing.price
        }

        _basketList.value = current
        calculateTotal()
    }

    // ----- QOLIP (minus/plus/remove) -----
    fun minus(item: BasketItem) {
        val list = _basketList.value!!.toMutableList()
        val idx = list.indexOfFirst { it.id == item.id }
        if (idx >= 0) {
            val it = list[idx]
            if (it.amount > 1) {
                it.amount -= 1
                it.totalPrice = it.amount * it.price
            } else {
                list.removeAt(idx)
            }
            _basketList.value = list
            calculateTotal()
        }
    }

    fun plus(item: BasketItem) {
        val list = _basketList.value!!.toMutableList()
        val idx = list.indexOfFirst { it.id == item.id }
        if (idx >= 0) {
            val it = list[idx]
            if (it.amount >= it.warehouseAmount) {
                warningToast(App.ctx,"Mahsulot yetarli emas")
                return
            }
            it.amount += 1
            it.totalPrice = it.amount * it.price
            _basketList.value = list.toList() // trigger LiveData
            calculateTotal()
        }
    }

    fun remove(item: BasketItem) {
        val list = _basketList.value!!.toMutableList()
        list.removeAll { it.id == item.id }
        _basketList.value = list
        calculateTotal()
    }

    private fun calculateTotal() {
        _totalPrice.value = _basketList.value?.sumOf { it.totalPrice } ?: 0
    }

    // ----- Chek chop etilgandan keyin: sales yozish va warehouse yangilash -----
    fun saveSaleAfterPrint(onComplete: ((Boolean) -> Unit)? = null) {
        val list = _basketList.value ?: emptyList()
        if (list.isEmpty()) {
            onComplete?.invoke(false)
            return
        }

        val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        var errors = false

        // Har bir item uchun parallel add + transaction
        val db = firestore

        // Biz har bir element uchun add sale va runTransaction qilamiz
        val tasks = list.map { item ->
            // 1) sale dokument
            val sale = hashMapOf(
                "productId" to item.id,
                "name" to item.name,
                "categoryId" to item.categoryId,
                "amount" to item.amount,
                "totalPrice" to item.totalPrice,
                "date" to date
            )
            // 2) Firestore sale qo'shish
            val addTask = db.collection("nonkabob_sales").add(sale)

            // 3) warehouse update (transaction) — faqat warehouseId to'g'ri bo'lsa
            val updateTask = if (item.warehouseId.isNotEmpty() && item.warehouseId != "0") {
                val docRef = db.collection("nonkabob_warehouse").document(item.warehouseId)
                db.runTransaction { t: Transaction ->
                    val snap = t.get(docRef)
                    val current = snap.getString("amount")?.toIntOrNull() ?: 0
                    val newValue = max(0, current - item.amount)
                    t.update(docRef, "amount", newValue.toString())
                    // update local cache immediately (best-effort)
                    warehouseCache[item.warehouseId] = newValue
                    null
                }
            } else {
                // Dummy successful task
                null
            }

            // Return pair of tasks (addTask + updateTask)
            Pair(addTask, updateTask)
        }

        // Wait for tasks to finish (best-effort aggregation with listeners)
        var remaining = tasks.size
        if (remaining == 0) {
            onComplete?.invoke(false)
            return
        }

        tasks.forEach { pair ->
            pair.first.addOnSuccessListener {
                // sale added
            }.addOnFailureListener {
                errors = true
            }.addOnCompleteListener {
                // if transaction exists, wait for it, else count done
                val trans = pair.second
                if (trans == null) {
                    remaining -= 1
                    if (remaining == 0) {
                        finalizeSave(!errors, onComplete)
                    }
                } else {
                    trans.addOnSuccessListener {
                        // transaction ok
                    }.addOnFailureListener {
                        errors = true
                    }.addOnCompleteListener {
                        remaining -= 1
                        if (remaining == 0) {
                            finalizeSave(!errors, onComplete)
                        }
                    }
                }
            }
        }
    }

    private fun finalizeSave(success: Boolean, onComplete: ((Boolean) -> Unit)?) {
        if (success) {
            // Tozalash
            _basketList.value = emptyList()
            calculateTotal()
            onComplete?.invoke(true)
        } else {
            errorToast(App.ctx, "Internet bilan aloqa yo'q")
            onComplete?.invoke(false)
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(App.ctx, msg, Toast.LENGTH_SHORT).show()
    }
}