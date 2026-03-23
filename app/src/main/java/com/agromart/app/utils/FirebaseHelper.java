package com.agromart.app.utils;

import android.net.Uri;

import com.agromart.app.models.CartItem;
import com.agromart.app.models.Product;
import com.agromart.app.models.User;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.UUID;

public class FirebaseHelper {

    private static FirebaseHelper instance;
    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final FirebaseStorage storage;

    private static final String USERS_COLLECTION = "users";
    private static final String PRODUCTS_COLLECTION = "products";
    private static final String CART_COLLECTION = "cart";
    private static final String PRODUCT_IMAGES_PATH = "product_images/";

    private FirebaseHelper() {
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }

    // ==================== AUTH ====================

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public boolean isLoggedIn() {
        return auth.getCurrentUser() != null;
    }

    public Task<AuthResult> signIn(String email, String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> signUp(String email, String password) {
        return auth.createUserWithEmailAndPassword(email, password);
    }

    public void signOut() {
        auth.signOut();
    }

    // ==================== USERS ====================

    public Task<Void> saveUser(String userId, User user) {
        return db.collection(USERS_COLLECTION).document(userId).set(user);
    }

    public Task<DocumentSnapshot> getUser(String userId) {
        return db.collection(USERS_COLLECTION).document(userId).get();
    }

    // ==================== PRODUCTS ====================

    public Task<DocumentReference> addProduct(Product product) {
        return db.collection(PRODUCTS_COLLECTION).add(product);
    }

    public Task<QuerySnapshot> getAllProducts() {
        return db.collection(PRODUCTS_COLLECTION)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get();
    }

    public Task<QuerySnapshot> getProductsByCategory(String category) {
        return db.collection(PRODUCTS_COLLECTION)
                .whereEqualTo("category", category)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get();
    }

    public Task<DocumentSnapshot> getProduct(String productId) {
        return db.collection(PRODUCTS_COLLECTION).document(productId).get();
    }

    // ==================== CART ====================

    public Task<DocumentReference> addToCart(CartItem cartItem) {
        return db.collection(CART_COLLECTION).add(cartItem);
    }

    public Task<QuerySnapshot> getCartItems(String userId) {
        return db.collection(CART_COLLECTION)
                .whereEqualTo("userId", userId)
                .get();
    }

    public Task<Void> updateCartItemQuantity(String cartItemId, int quantity) {
        return db.collection(CART_COLLECTION)
                .document(cartItemId)
                .update("quantity", quantity);
    }

    public Task<Void> removeCartItem(String cartItemId) {
        return db.collection(CART_COLLECTION).document(cartItemId).delete();
    }

    public Task<QuerySnapshot> findCartItem(String userId, String productId) {
        return db.collection(CART_COLLECTION)
                .whereEqualTo("userId", userId)
                .whereEqualTo("productId", productId)
                .get();
    }

    public Task<Void> clearCart(String userId) {
        return getCartItems(userId).continueWithTask(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                com.google.firebase.firestore.WriteBatch batch = db.batch();
                for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                    batch.delete(doc.getReference());
                }
                return batch.commit();
            }
            return null;
        });
    }

    // ==================== STORAGE ====================

    public UploadTask uploadProductImage(Uri imageUri) {
        String fileName = PRODUCT_IMAGES_PATH + UUID.randomUUID().toString() + ".jpg";
        StorageReference ref = storage.getReference().child(fileName);
        return ref.putFile(imageUri);
    }

    public Task<Uri> getDownloadUrl(StorageReference ref) {
        return ref.getDownloadUrl();
    }
}
