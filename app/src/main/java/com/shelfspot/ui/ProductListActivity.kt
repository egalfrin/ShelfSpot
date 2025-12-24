package com.shelfspot.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shelfspot.R
import com.shelfspot.data.entity.Product
import com.shelfspot.ui.adapter.ProductAdapter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ProductListActivity : AppCompatActivity() {

    private lateinit var productAdapter: ProductAdapter
    private val viewModel: ProductViewModel by viewModels()
    private var allProducts = listOf<Product>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_product_list)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val recyclerView = findViewById<RecyclerView>(R.id.product_recycler_view)
        val searchBox = findViewById<EditText>(R.id.search_box)
        val addProductButton = findViewById<Button>(R.id.add_product_button)

        productAdapter = ProductAdapter { product ->
            val intent = Intent(this, ScanActivity::class.java)
            intent.putExtra("PRODUCT_ID", product.id)
            startActivity(intent)
        }

        recyclerView.apply {
            layoutManager = LinearLayoutManager(this@ProductListActivity)
            adapter = productAdapter
        }

        lifecycleScope.launch {
            viewModel.products.collectLatest {
                allProducts = it
                productAdapter.updateProducts(it)
                searchBox.text.clear() // Or re-apply filter
            }
        }

        addProductButton.setOnClickListener {
            startActivity(Intent(this, ProductEditActivity::class.java))
        }

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val filteredProducts = allProducts.filter {
                    it.name.contains(s.toString(), ignoreCase = true) ||
                    it.brand?.contains(s.toString(), ignoreCase = true) == true
                }
                productAdapter.updateProducts(filteredProducts)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadProducts() // Refresh product list
    }
}
