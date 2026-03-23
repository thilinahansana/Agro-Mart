package com.agromart.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.agromart.app.R;
import com.agromart.app.adapters.CartAdapter;
import com.agromart.app.models.CartItem;
import com.agromart.app.utils.FirebaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class CartActivity extends AppCompatActivity implements CartAdapter.CartActionListener {

    private RecyclerView rvCart;
    private LinearLayout emptyView, bottomSection;
    private TextView tvSubtotal, tvDeliveryFee, tvTotal;
    private MaterialButton btnCheckout, btnBrowse;
    private CartAdapter adapter;
    private FirebaseHelper firebaseHelper;
    private List<CartItem> cartItems = new ArrayList<>();

    private static final double DELIVERY_FEE = 150.00;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        firebaseHelper = FirebaseHelper.getInstance();
        initViews();
        setupRecyclerView();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCartItems();
    }

    private void initViews() {
        rvCart = findViewById(R.id.rvCart);
        emptyView = findViewById(R.id.emptyView);
        bottomSection = findViewById(R.id.bottomSection);
        tvSubtotal = findViewById(R.id.tvSubtotal);
        tvDeliveryFee = findViewById(R.id.tvDeliveryFee);
        tvTotal = findViewById(R.id.tvTotal);
        btnCheckout = findViewById(R.id.btnCheckout);
        btnBrowse = findViewById(R.id.btnBrowse);
    }

    private void setupRecyclerView() {
        adapter = new CartAdapter(this, new ArrayList<>(), this);
        rvCart.setLayoutManager(new LinearLayoutManager(this));
        rvCart.setAdapter(adapter);
    }

    private void setupListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> onBackPressed());

        btnBrowse.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });

        btnCheckout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Checkout")
                    .setMessage("Proceeding to checkout. Your order total is " + tvTotal.getText())
                    .setPositiveButton("Confirm", (dialog, which) -> {
                        processCheckout();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });
    }

    private void loadCartItems() {
        if (firebaseHelper.getCurrentUser() == null) {
            showEmptyState();
            return;
        }

        String userId = firebaseHelper.getCurrentUser().getUid();
        firebaseHelper.getCartItems(userId)
                .addOnSuccessListener(querySnapshot -> {
                    cartItems.clear();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        CartItem item = doc.toObject(CartItem.class);
                        if (item != null) {
                            item.setId(doc.getId());
                            cartItems.add(item);
                        }
                    }

                    adapter.updateList(new ArrayList<>(cartItems));
                    updateUI();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load cart", Toast.LENGTH_SHORT).show();
                });
    }

    private void updateUI() {
        if (cartItems.isEmpty()) {
            showEmptyState();
        } else {
            showCartContent();
            updateTotals();
        }
    }

    private void showEmptyState() {
        emptyView.setVisibility(View.VISIBLE);
        rvCart.setVisibility(View.GONE);
        bottomSection.setVisibility(View.GONE);
    }

    private void showCartContent() {
        emptyView.setVisibility(View.GONE);
        rvCart.setVisibility(View.VISIBLE);
        bottomSection.setVisibility(View.VISIBLE);
    }

    private void updateTotals() {
        double subtotal = 0;
        for (CartItem item : cartItems) {
            subtotal += item.getTotalPrice();
        }

        double deliveryFee = cartItems.isEmpty() ? 0 : DELIVERY_FEE;
        double total = subtotal + deliveryFee;

        tvSubtotal.setText(String.format("Rs. %.2f", subtotal));
        tvDeliveryFee.setText(String.format("Rs. %.2f", deliveryFee));
        tvTotal.setText(String.format("Rs. %.2f", total));
    }

    private void processCheckout() {
        if (firebaseHelper.getCurrentUser() == null) return;

        btnCheckout.setEnabled(false);
        btnCheckout.setText("Processing...");

        String userId = firebaseHelper.getCurrentUser().getUid();
        firebaseHelper.clearCart(userId)
                .addOnSuccessListener(aVoid -> {
                    btnCheckout.setEnabled(true);
                    btnCheckout.setText(getString(R.string.checkout));
                    cartItems.clear();
                    adapter.updateList(new ArrayList<>());
                    updateUI();
                    Toast.makeText(this, "Order placed successfully!", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> {
                    btnCheckout.setEnabled(true);
                    btnCheckout.setText(getString(R.string.checkout));
                    Toast.makeText(this, "Checkout failed. Please try again.", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onQuantityChanged(CartItem item, int newQuantity) {
        firebaseHelper.updateCartItemQuantity(item.getId(), newQuantity)
                .addOnSuccessListener(aVoid -> {
                    item.setQuantity(newQuantity);
                    adapter.notifyDataSetChanged();
                    updateTotals();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to update quantity", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onItemRemoved(CartItem item) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.remove)
                .setMessage("Remove " + item.getProductName() + " from cart?")
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    firebaseHelper.removeCartItem(item.getId())
                            .addOnSuccessListener(aVoid -> {
                                cartItems.remove(item);
                                adapter.updateList(new ArrayList<>(cartItems));
                                updateUI();
                                Toast.makeText(this, "Item removed", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Failed to remove item", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }
}
