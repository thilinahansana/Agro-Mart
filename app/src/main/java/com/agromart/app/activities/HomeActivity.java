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

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agromart.app.R;
import com.agromart.app.adapters.ProductAdapter;
import com.agromart.app.models.Product;
import com.agromart.app.utils.FirebaseHelper;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class HomeActivity extends AppCompatActivity implements ProductAdapter.OnProductClickListener {

    private RecyclerView rvProducts;
    private ProgressBar progressBar;
    private TextView tvGreeting, tvCartBadge;
    private EditText etSearch;
    private ProductAdapter adapter;
    private FirebaseHelper firebaseHelper;
    private List<Product> allProducts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        firebaseHelper = FirebaseHelper.getInstance();
        initViews();
        setupRecyclerView();
        setupListeners();
        loadUserName();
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
        tvGreeting = findViewById(R.id.tvGreeting);
        tvCartBadge = findViewById(R.id.tvCartBadge);
        etSearch = findViewById(R.id.etSearch);
    }

    private void setupRecyclerView() {
        adapter = new ProductAdapter(this, new ArrayList<>(), this);
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        rvProducts.setAdapter(adapter);
    }

    private void setupListeners() {
        findViewById(R.id.cardVegetables).setOnClickListener(v -> {
            openProductList("Vegetables");
        });

        findViewById(R.id.cardFruits).setOnClickListener(v -> {
            openProductList("Fruits");
        });

        findViewById(R.id.cartContainer).setOnClickListener(v -> {
            startActivity(new Intent(this, CartActivity.class));
        });

        findViewById(R.id.btnLogout).setOnClickListener(v -> showLogoutDialog());

        ExtendedFloatingActionButton fabSell = findViewById(R.id.fabSell);
        fabSell.setOnClickListener(v -> {
            startActivity(new Intent(this, SellProductActivity.class));
        });

        findViewById(R.id.tvViewAll).setOnClickListener(v -> {
            openProductList("All");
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

    private void loadUserName() {
        if (firebaseHelper.getCurrentUser() != null) {
            firebaseHelper.getUser(firebaseHelper.getCurrentUser().getUid())
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String name = doc.getString("fullName");
                            if (name != null && !name.isEmpty()) {
                                tvGreeting.setText(String.format("Hello, %s!", name.split(" ")[0]));
                            }
                        }
                    });
        }
    }

    private void loadProducts() {
        progressBar.setVisibility(View.VISIBLE);

        firebaseHelper.getAllProducts()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful() && task.getResult() != null) {
                        allProducts.clear();
                        for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                            Product product = doc.toObject(Product.class);
                            if (product != null) {
                                product.setId(doc.getId());
                                allProducts.add(product);
                            }
                        }
                        adapter.updateList(new ArrayList<>(allProducts));
                    } else {
                        Toast.makeText(this, "Failed to load products", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void filterProducts(String query) {
        if (query.isEmpty()) {
            adapter.updateList(new ArrayList<>(allProducts));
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

    private void openProductList(String category) {
        Intent intent = new Intent(this, ProductListActivity.class);
        intent.putExtra("category", category);
        startActivity(intent);
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout)
                .setMessage(R.string.logout_confirm)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    firebaseHelper.signOut();
                    Intent intent = new Intent(HomeActivity.this, SignInActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    @Override
    public void onProductClick(Product product) {
        Intent intent = new Intent(this, SingleProductActivity.class);
        intent.putExtra("product", product);
        startActivity(intent);
    }
}
