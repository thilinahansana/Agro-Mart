package com.agromart.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.agromart.app.R;
import com.agromart.app.models.CartItem;
import com.agromart.app.models.Product;
import com.agromart.app.utils.FirebaseHelper;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;

public class SingleProductActivity extends AppCompatActivity {

    private ImageView ivProduct;
    private TextView tvProductName, tvPrice, tvDescription, tvCategory, tvSeller;
    private TextView tvQuantity, tvTotalPrice, tvCartBadge;
    private MaterialButton btnMinus, btnPlus, btnAddToCart;
    private FirebaseHelper firebaseHelper;
    private Product product;
    private int quantity = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_single_product);

        firebaseHelper = FirebaseHelper.getInstance();
        product = (Product) getIntent().getSerializableExtra("product");

        if (product == null) {
            Toast.makeText(this, "Product not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        populateData();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCartBadge();
    }

    private void initViews() {
        ivProduct = findViewById(R.id.ivProduct);
        tvProductName = findViewById(R.id.tvProductName);
        tvPrice = findViewById(R.id.tvPrice);
        tvDescription = findViewById(R.id.tvDescription);
        tvCategory = findViewById(R.id.tvCategory);
        tvSeller = findViewById(R.id.tvSeller);
        tvQuantity = findViewById(R.id.tvQuantity);
        tvTotalPrice = findViewById(R.id.tvTotalPrice);
        tvCartBadge = findViewById(R.id.tvCartBadge);
        btnMinus = findViewById(R.id.btnMinus);
        btnPlus = findViewById(R.id.btnPlus);
        btnAddToCart = findViewById(R.id.btnAddToCart);
    }

    private void populateData() {
        tvProductName.setText(product.getName());
        tvPrice.setText(String.format("Rs. %.2f", product.getPrice()));
        tvDescription.setText(product.getDescription());
        tvSeller.setText(product.getSellerName() != null ? product.getSellerName() : "Unknown");

        tvCategory.setText(product.getCategory());
        if ("Fruits".equalsIgnoreCase(product.getCategory())) {
            tvCategory.setBackgroundResource(R.drawable.bg_category_fruits);
        } else {
            tvCategory.setBackgroundResource(R.drawable.bg_category_vegetables);
        }

        updateTotalPrice();

        if (product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
            Glide.with(this)
                    .load(product.getImageUrl())
                    .transform(new CenterCrop(), new RoundedCorners(40))
                    .placeholder(R.drawable.bg_image_placeholder)
                    .error(R.drawable.bg_image_placeholder)
                    .into(ivProduct);
        }
    }

    private void setupListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> onBackPressed());

        findViewById(R.id.cartContainer).setOnClickListener(v -> {
            startActivity(new Intent(this, CartActivity.class));
        });

        btnPlus.setOnClickListener(v -> {
            quantity++;
            tvQuantity.setText(String.valueOf(quantity));
            updateTotalPrice();
        });

        btnMinus.setOnClickListener(v -> {
            if (quantity > 1) {
                quantity--;
                tvQuantity.setText(String.valueOf(quantity));
                updateTotalPrice();
            }
        });

        btnAddToCart.setOnClickListener(v -> addToCart());
    }

    private void updateTotalPrice() {
        double total = product.getPrice() * quantity;
        tvTotalPrice.setText(String.format("Rs. %.2f", total));
    }

    private void addToCart() {
        if (firebaseHelper.getCurrentUser() == null) {
            Toast.makeText(this, "Please sign in first", Toast.LENGTH_SHORT).show();
            return;
        }

        btnAddToCart.setEnabled(false);
        String userId = firebaseHelper.getCurrentUser().getUid();

        firebaseHelper.findCartItem(userId, product.getId())
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentSnapshot existingDoc = querySnapshot.getDocuments().get(0);
                        CartItem existingItem = existingDoc.toObject(CartItem.class);
                        if (existingItem != null) {
                            int newQty = existingItem.getQuantity() + quantity;
                            firebaseHelper.updateCartItemQuantity(existingDoc.getId(), newQty)
                                    .addOnSuccessListener(aVoid -> {
                                        btnAddToCart.setEnabled(true);
                                        Toast.makeText(this, getString(R.string.added_to_cart), Toast.LENGTH_SHORT).show();
                                        updateCartBadge();
                                    })
                                    .addOnFailureListener(e -> {
                                        btnAddToCart.setEnabled(true);
                                        Toast.makeText(this, "Failed to update cart", Toast.LENGTH_SHORT).show();
                                    });
                        }
                    } else {
                        CartItem cartItem = new CartItem(
                                product.getId(),
                                product.getName(),
                                product.getPrice(),
                                quantity,
                                product.getImageUrl(),
                                userId
                        );

                        firebaseHelper.addToCart(cartItem)
                                .addOnSuccessListener(docRef -> {
                                    btnAddToCart.setEnabled(true);
                                    Toast.makeText(this, getString(R.string.added_to_cart), Toast.LENGTH_SHORT).show();
                                    updateCartBadge();
                                })
                                .addOnFailureListener(e -> {
                                    btnAddToCart.setEnabled(true);
                                    Toast.makeText(this, "Failed to add to cart", Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    btnAddToCart.setEnabled(true);
                    Toast.makeText(this, "Error checking cart", Toast.LENGTH_SHORT).show();
                });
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
}
