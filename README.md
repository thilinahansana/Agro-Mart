# Agro Mart - Fresh Produce Marketplace

An Android application for buying and selling fresh fruits and vegetables, built with Java and Firebase.

## Features

- **User Authentication** - Sign In / Sign Up with Firebase Auth
- **Product Categories** - Browse Vegetables and Fruits
- **Sell Products** - Upload and list your produce with images
- **Product Details** - View detailed product information
- **Shopping Cart** - Add/remove items, adjust quantities
- **Search** - Filter products by name
- **Checkout** - Order summary with delivery fee calculation

## Tech Stack

- **Language:** Java
- **IDE:** Android Studio
- **Database:** Firebase Firestore
- **Authentication:** Firebase Auth
- **Image Storage:** Firebase Storage
- **Image Loading:** Glide
- **UI:** Material Design Components

## Firebase Setup (Required)

Before building the app, you must configure Firebase:

### Step 1: Create Firebase Project
1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Click "Add Project" and name it "AgroMart"
3. Follow the setup wizard

### Step 2: Add Android App to Firebase
1. In your Firebase project, click "Add app" > Android
2. Enter package name: `com.agromart.app`
3. Enter app nickname: "Agro Mart"
4. Download `google-services.json`
5. Place `google-services.json` in the `app/` directory

### Step 3: Enable Firebase Services
1. **Authentication:** Go to Authentication > Sign-in method > Enable "Email/Password"
2. **Firestore:** Go to Firestore Database > Create database > Start in test mode
3. **Storage:** Go to Storage > Get started > Start in test mode

### Step 4: Firestore Security Rules (Production)
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    match /products/{productId} {
      allow read: if true;
      allow write: if request.auth != null;
    }
    match /cart/{cartId} {
      allow read, write: if request.auth != null;
    }
  }
}
```

### Step 5: Storage Security Rules (Production)
```
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /product_images/{allPaths=**} {
      allow read: if true;
      allow write: if request.auth != null;
    }
  }
}
```

## Building the Project

1. Open the project in Android Studio
2. Ensure `google-services.json` is in the `app/` folder
3. Sync Gradle files
4. Build and run on an emulator or physical device

## Project Structure

```
app/src/main/java/com/agromart/app/
├── activities/
│   ├── SplashActivity.java      - App launch screen
│   ├── SignInActivity.java       - User login
│   ├── SignUpActivity.java       - New user registration
│   ├── HomeActivity.java         - Main screen with categories
│   ├── ProductListActivity.java  - Category product listing
│   ├── SingleProductActivity.java - Product detail view
│   ├── SellProductActivity.java  - Publish new products
│   └── CartActivity.java         - Shopping cart
├── adapters/
│   ├── ProductAdapter.java       - Product grid adapter
│   └── CartAdapter.java          - Cart list adapter
├── models/
│   ├── Product.java              - Product data model
│   ├── CartItem.java             - Cart item data model
│   └── User.java                 - User data model
└── utils/
    └── FirebaseHelper.java       - Firebase operations singleton
```

## Firestore Collections

- **users** - User profiles (fullName, email, phone)
- **products** - Product listings (name, description, price, category, imageUrl, sellerId, sellerName)
- **cart** - Cart items (productId, productName, price, quantity, imageUrl, userId)

## Requirements

- Android Studio Arctic Fox or later
- Min SDK: 24 (Android 7.0)
- Target SDK: 34 (Android 14)
- Java 17
