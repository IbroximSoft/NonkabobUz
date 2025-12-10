package uz.ibrohim.nonkabobuz

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.dantsu.escposprinter.EscPosPrinter
import com.dantsu.escposprinter.connection.bluetooth.BluetoothPrintersConnections
import com.google.firebase.firestore.FirebaseFirestore
import uz.ibrohim.nonkabobuz.adapter.BasketAdapter
import uz.ibrohim.nonkabobuz.adapter.CategoryAdapter
import uz.ibrohim.nonkabobuz.adapter.ProductAdapter
import uz.ibrohim.nonkabobuz.basket.BasketViewModel
import uz.ibrohim.nonkabobuz.databinding.FragmentHomeBinding
import uz.ibrohim.nonkabobuz.item.BasketItem
import uz.ibrohim.nonkabobuz.item.ProductsItem
import uz.ibrohim.nonkabobuz.utils.categoryData
import uz.ibrohim.nonkabobuz.utils.errorToast
import uz.ibrohim.nonkabobuz.utils.setupAutoFitGrid
import uz.ibrohim.nonkabobuz.utils.successToast
import java.text.DecimalFormat
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: BasketViewModel
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var productAdapter: ProductAdapter
    private lateinit var basketAdapter: BasketAdapter
    private val categories = categoryData()

    // Activity result launcher for legacy permissions if needed
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        // nothing special here — just log
        Log.d("PERMS", "granted: $perms")
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[BasketViewModel::class.java]

        setupBasketRv()
        observeBasket()
        getCategory()

        // load warehouse cache once when fragment visible
        viewModel.loadWarehouseData()

        productAdapter = ProductAdapter(object : ProductAdapter.OnProductClickListener {
            override fun onAddClick(item: ProductsItem, position: Int) {
                viewModel.addProduct(item)
            }
        })
        binding.productRv.adapter = productAdapter

        binding.basketCheck.setOnClickListener {
            getCheck()
        }

        ensureBluetoothPermissions()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun getCategory() {
        categoryAdapter = CategoryAdapter(categories) { item ->
            categoryAdapter.selectCategory(item.id)
            getProducts(item.id)
        }

        binding.apply {
            catRv.adapter = categoryAdapter
            val defaultId = categories.first().id
            categoryAdapter.selectCategory(defaultId)
            getProducts(defaultId)
        }
    }

    private fun getProducts(categoryId: Int) {
        setupAutoFitGrid(requireContext(), resources, binding.productRv, 280)
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

        binding.productRv.isVisible = false
        binding.productProgress.isVisible = true

        db.collection("nonkabob_products")
            .whereEqualTo("categoryId", categoryId)
            .get()
            .addOnSuccessListener { result ->
                val list = ArrayList<ProductsItem>()
                for (doc in result) {
                    val item = ProductsItem(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        price = doc.getString("price") ?: "0",
                        image = doc.getString("image") ?: "",
                        categoryId = doc.getLong("categoryId")?.toInt() ?: 0,
                        warehouseId = doc.getString("warehouseId") ?: "0"
                    )
                    list.add(item)
                }
                productAdapter.productData(list)
                binding.productProgress.isVisible = false
                binding.productRv.isVisible = true
            }
            .addOnFailureListener {
                binding.productProgress.isVisible = false
                errorToast("Internet bilan aloqa yo'q")
            }
    }

    private fun setupBasketRv() {
        basketAdapter = BasketAdapter(object : BasketAdapter.OnProductClickListener {
            override fun onMinusClick(item: BasketItem, position: Int) {
                viewModel.minus(item)
            }

            override fun onPlusClick(item: BasketItem, position: Int) {
                viewModel.plus(item)
            }

            override fun onClearClick(item: BasketItem, position: Int) {
                viewModel.remove(item)
            }
        })
        binding.basketRv.adapter = basketAdapter
    }

    private fun observeBasket() {
        viewModel.basketList.observe(viewLifecycleOwner) { items ->
            // Replace list contents (no duplicates)
            basketAdapter.productData(items)
        }

        viewModel.totalPrice.observe(viewLifecycleOwner) { total ->
            val formatted = DecimalFormat("#,###").format(total)
            binding.basketTotal.text = formatted
        }
    }

    private fun getCheck() {
        val list = viewModel.basketList.value ?: emptyList()
        if (list.isEmpty()) {
            errorToast("Savat bo‘sh")
            return
        }

        printReceiptBluetooth(list) { success ->
            if (success) {
                viewModel.saveSaleAfterPrint()
            } else {
                errorToast("Chop etishda xatolik")
            }
        }
    }

    // ----- Bluetooth print -----
    private fun printReceiptBluetooth(list: List<BasketItem>, onPrinted: (Boolean) -> Unit) {
        try {
            val connection = BluetoothPrintersConnections.selectFirstPaired()
            if (connection == null) {
                errorToast("Bluetooth printerni topib bo'lmadi. Iltimos qurilmangiz bilan pairing qiling.")
                onPrinted(false)
                return
            }

            // dotsPerLine: 72f for 80mm printer; 48f for 58mm. XP-P801A - tekshiring (ko'pincha 72)
            val printer = EscPosPrinter(connection, 203, 72f, 48)
            val receipt = buildReceipt(list)
            printer.printFormattedText(receipt)
            successToast("Chek chop etildi")
            onPrinted(true)
        } catch (e: Exception) {
            e.printStackTrace()
            errorToast("Printer xatolik: ${e.message}")
            onPrinted(false)
        }
    }

    private fun buildReceipt(list: List<BasketItem>): String {
        val sb = StringBuilder()
        val line = "------------------------------------------\n" // ~42-44 chars, moslang
        sb.append("[C]<b><font size='big'>NONKABOB</font></b>\n")
        sb.append("[C]Manzil: Navoiy shahar\n")
        sb.append("[C]Tel: +998 XX XXX XX XX\n")
        sb.append(line)
        sb.append("[C]<b>BUYURTMA</b>\n")
        sb.append(line)
        list.forEach {
            sb.append("[L]${it.name}\n")
            sb.append("[L]  ${it.amount} x ${DecimalFormat("#,###").format(it.price)} [R]${DecimalFormat("#,###").format(it.totalPrice)} so'm\n")
        }
        sb.append(line)
        val total = list.sumOf { it.totalPrice }
        sb.append("[L]<b>Jami:</b>[R]<b>${DecimalFormat("#,###").format(total)} so'm</b>\n")
        sb.append(line)
        sb.append("[C]Rahmat! Yana tashrif buyuring!\n")
        return sb.toString()
    }

    // ----- Permissions -----
    private fun ensureBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val perms = arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            val needed = perms.filter { ActivityCompat.checkSelfPermission(requireContext(), it) != PackageManager.PERMISSION_GRANTED }
            if (needed.isNotEmpty()) {
                requestPermissionLauncher.launch(needed.toTypedArray())
            }
        } else {
            // for Android < S, optionally request LOCATION if you rely on discovery
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
            }
        }
    }

}