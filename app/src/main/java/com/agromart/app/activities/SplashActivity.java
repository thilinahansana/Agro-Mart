package com.agromart.app.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;

import androidx.appcompat.app.AppCompatActivity;

import com.agromart.app.R;
import com.agromart.app.utils.FirebaseHelper;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        animateLogo();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (FirebaseHelper.getInstance().isLoggedIn()) {
                startActivity(new Intent(SplashActivity.this, HomeActivity.class));
            } else {
                startActivity(new Intent(SplashActivity.this, SignInActivity.class));
            }
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }, 2500);
    }

    private void animateLogo() {
        AnimationSet animationSet = new AnimationSet(true);

        ScaleAnimation scale = new ScaleAnimation(
                0.5f, 1.0f, 0.5f, 1.0f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(800);

        AlphaAnimation fade = new AlphaAnimation(0.0f, 1.0f);
        fade.setDuration(800);

        animationSet.addAnimation(scale);
        animationSet.addAnimation(fade);

        findViewById(R.id.iconContainer).startAnimation(animationSet);

        AlphaAnimation textFade = new AlphaAnimation(0.0f, 1.0f);
        textFade.setDuration(600);
        textFade.setStartOffset(400);
        findViewById(R.id.tvAppName).startAnimation(textFade);

        AlphaAnimation taglineFade = new AlphaAnimation(0.0f, 1.0f);
        taglineFade.setDuration(600);
        taglineFade.setStartOffset(600);
        findViewById(R.id.tvTagline).startAnimation(taglineFade);
    }
}
