package com.agromart.app.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.agromart.app.R;
import com.agromart.app.models.Product;
import com.agromart.app.utils.FirebaseHelper;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class SellProductActivity extends AppCompatActivity {

    private TextInputEditText etProductName, etDescription, etPrice;
    private TextInputLayout tilProductName, tilDescription, tilPrice;
    private RadioGroup rgCategory;
    private ImageView ivProductImage;
    private LinearLayout uploadPlaceholder;
    private MaterialButton btnPublish;
    private ProgressBar progressBar;
    private FirebaseHelper firebaseHelper;
    private Uri selectedImageUri;

    private final ActivityResultLauncher<Intent> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    if (selectedImageUri != null) {
                        ivProductImage.setVisibility(View.VISIBLE);
                        uploadPlaceholder.setVisibility(View.GONE);
                        Glide.with(this)
                                .load(selectedImageUri)
                                .centerCrop()
                                .into(ivProductImage);
                    }
                }
            });

    private static final int PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sell_product);

        firebaseHelper = FirebaseHelper.getInstance();
        initViews();
        setupListeners();
    }

    private void initViews() {
        etProductName = findViewById(R.id.etProductName);
        etDescription = findViewById(R.id.etDescription);
        etPrice = findViewById(R.id.etPrice);
        tilProductName = findViewById(R.id.tilProductName);
        tilDescription = findViewById(R.id.tilDescription);
        tilPrice = findViewById(R.id.tilPrice);
        rgCategory = findViewById(R.id.rgCategory);
        ivProductImage = findViewById(R.id.ivProductImage);
        uploadPlaceholder = findViewById(R.id.uploadPlaceholder);
        btnPublish = findViewById(R.id.btnPublish);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupListeners() {
        findViewById(R.id.btnBack).setOnClickListener(v -> onBackPressed());

        findViewById(R.id.imageUploadContainer).setOnClickListener(v -> openImagePicker());

        btnPublish.setOnClickListener(v -> attemptPublish());
    }

    private void openImagePicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES}, PERMISSION_REQUEST_CODE);
                return;
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, PERMISSION_REQUEST_CODE);
                return;
            }
        }

        launchImagePicker();
    }

    private void launchImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchImagePicker();
            } else {
                Toast.makeText(this, "Permission required to select images", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void attemptPublish() {
        clearErrors();

        String name = getText(etProductName);
        String description = getText(etDescription);
        String priceStr = getText(etPrice);

        if (TextUtils.isEmpty(name)) {
            tilProductName.setError("Product name is required");
            etProductName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(description)) {
            tilDescription.setError("Description is required");
            etDescription.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(priceStr)) {
            tilPrice.setError("Price is required");
            etPrice.requestFocus();
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr);
            if (price <= 0) {
                tilPrice.setError("Price must be greater than 0");
                return;
            }
        } catch (NumberFormatException e) {
            tilPrice.setError("Invalid price");
            return;
        }

        int selectedCategory = rgCategory.getCheckedRadioButtonId();
        if (selectedCategory == -1) {
            Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }

        String category = selectedCategory == R.id.rbVegetables ? "Vegetables" : "Fruits";

        if (selectedImageUri == null) {
            Toast.makeText(this, "Please upload a product image", Toast.LENGTH_SHORT).show();
            return;
        }

        if (firebaseHelper.getCurrentUser() == null) {
            Toast.makeText(this, "Please sign in first", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);
        uploadImageAndPublish(name, description, price, category);
    }

    private void uploadImageAndPublish(String name, String description, double price, String category) {
        firebaseHelper.uploadProductImage(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    taskSnapshot.getStorage().getDownloadUrl()
                            .addOnSuccessListener(downloadUri -> {
                                publishProduct(name, description, price, category, downloadUri.toString());
                            })
                            .addOnFailureListener(e -> {
                                showLoading(false);
                                Toast.makeText(this, "Failed to get image URL", Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to upload image: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void publishProduct(String name, String description, double price,
                                String category, String imageUrl) {
        String sellerId = firebaseHelper.getCurrentUser().getUid();

        firebaseHelper.getUser(sellerId)
                .addOnSuccessListener(doc -> {
                    String sellerName = "Unknown Seller";
                    if (doc.exists()) {
                        String fullName = doc.getString("fullName");
                        if (fullName != null) sellerName = fullName;
                    }

                    Product product = new Product(name, description, price, category,
                            imageUrl, sellerId, sellerName);

                    firebaseHelper.addProduct(product)
                            .addOnSuccessListener(docRef -> {
                                showLoading(false);
                                Toast.makeText(this, getString(R.string.product_published), Toast.LENGTH_SHORT).show();
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                showLoading(false);
                                Toast.makeText(this, "Failed to publish: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to get seller info", Toast.LENGTH_SHORT).show();
                });
    }

    private void clearErrors() {
        tilProductName.setError(null);
        tilDescription.setError(null);
        tilPrice.setError(null);
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnPublish.setEnabled(!show);
        btnPublish.setText(show ? "Publishing..." : getString(R.string.publish));
    }
}
