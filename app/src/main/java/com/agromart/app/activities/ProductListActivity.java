package com.agromart.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agromart.app.R;
import com.agromart.app.adapters.ProductAdapter;
import com.agromart.app.models.Product;
import com.agromart.app.utils.FirebaseHelper;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ProductListActivity extends AppCompatActivity implements ProductAdapter.OnProductClickListener {

    private RecyclerView rvProducts;
    private ProgressBar progressBar;
    private TextView tvTitle, tvEmpty, tvCartBadge;
    private EditText etSearch;
    private ProductAdapter adapter;
    private FirebaseHelper firebaseHelper;
    private List<Product> allProducts = new ArrayList<>();
    private String category;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list);

        firebaseHelper = FirebaseHelper.getInstance();
        category = getIntent().getStringExtra("category");
        if (category == null) category = "All";

        initViews();
        setupRecyclerView();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProducts();
        updateCartBadge();
    }

    private void initViews() {
        rvProducts = findViewById(R.id.rvProducts);
        progressBar = findViewById(R.id.progressBar);
        tvTitle = findViewById(R.id.tvTitle);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvCartBadge = findViewById(R.id.tvCartBadge);
        etSearch = findViewById(R.id.etSearch);

        tvTitle.setText(category.equals("All") ? "All Products" : category);
    }

    private void setupRecyclerView() {
        adapter = new ProductAdapter(this, new ArrayList<>(), this);
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        rvProducts.setAdapter(adapter);
    }

    private void setupListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> onBackPressed());

        findViewById(R.id.cartContainer).setOnClickListener(v -> {
            startActivity(new Intent(this, CartActivity.class));
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterProducts(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadProducts() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        com.google.android.gms.tasks.Task<com.google.firebase.firestore.QuerySnapshot> task;
        if (category.equals("All")) {
            task = firebaseHelper.getAllProducts();
        } else {
            task = firebaseHelper.getProductsByCategory(category);
        }

        task.addOnCompleteListener(result -> {
            progressBar.setVisibility(View.GONE);
            if (result.isSuccessful() && result.getResult() != null) {
                allProducts.clear();
                for (DocumentSnapshot doc : result.getResult().getDocuments()) {
                    Product product = doc.toObject(Product.class);
                    if (product != null) {
                        product.setId(doc.getId());
                        allProducts.add(product);
                    }
                }
                adapter.updateList(new ArrayList<>(allProducts));

                if (allProducts.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                }
            } else {
                Toast.makeText(this, "Failed to load products", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filterProducts(String query) {
        if (query.isEmpty()) {
            adapter.updateList(new ArrayList<>(allProducts));
            tvEmpty.setVisibility(allProducts.isEmpty() ? View.VISIBLE : View.GONE);
            return;
        }

        String lowerQuery = query.toLowerCase();
        List<Product> filtered = new ArrayList<>();
        for (Product p : allProducts) {
            if (p.getName() != null && p.getName().toLowerCase().contains(lowerQuery)) {
                filtered.add(p);
            }
        }
        adapter.updateList(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void updateCartBadge() {
        if (firebaseHelper.getCurrentUser() == null) return;

        firebaseHelper.getCartItems(firebaseHelper.getCurrentUser().getUid())
                .addOnSuccessListener(querySnapshot -> {
                    int count = querySnapshot.size();
                    if (count > 0) {
                        tvCartBadge.setVisibility(View.VISIBLE);
                        tvCartBadge.setText(String.valueOf(count));
                    } else {
                        tvCartBadge.setVisibility(View.GONE);
                    }
                });
    }

    @Override
    public void onProductClick(Product product) {
        Intent intent = new Intent(this, SingleProductActivity.class);
        intent.putExtra("product", product);
        startActivity(intent);
    }
}
