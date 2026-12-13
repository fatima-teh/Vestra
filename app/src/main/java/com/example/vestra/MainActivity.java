
package com.example.vestra;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    private ImageView ivOnboarding;

    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvDescription;
    private TextView tvFeatureLabel;
    private TextView tvSkip;

    private Button btnGetStarted;

    private View[] dots;

    private int currentPage = 0;

    private boolean keepSplash = true;

    // Onboarding headings

    private final String[] titles = {
            "Great style starts",
            "Meet your personal",
            "Make every day"
    };

    // Onboarding subtitles

    private final String[] subtitles = {
            "with what you own.",
            "style intelligence.",
            "a well-dressed day."
    };

    // Onboarding descriptions

    private final String[] descriptions = {

            "Organize your wardrobe, discover new combinations and make getting dressed effortless.",

            "Get intelligent outfit recommendations based on your occasion, season and clothing colors.",

            "Save your favorite looks and plan what to wear for university, work and every special occasion."
    };

    // Feature labels

    private final String[] featureLabels = {
            "01 / YOUR DIGITAL WARDROBE",
            "02 / INTELLIGENT STYLING",
            "03 / PLAN YOUR STYLE"
    };

    // Premium onboarding images

    private final int[] images = {
            R.drawable.onboarding_wardrobe,
            R.drawable.onboarding_style,
            R.drawable.onboarding_planner
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        boolean keepLoggedIn = getSharedPreferences("VestraAuthPrefs", MODE_PRIVATE)
                .getBoolean("keep_logged_in", true);
        if (keepLoggedIn && FirebaseAuth.getInstance().getCurrentUser() != null) {
            Intent intent = new Intent(MainActivity.this, HomeActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        // Install native splash screen

        SplashScreen splashScreen =
                SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);

        keepSplash = savedInstanceState == null;

        splashScreen.setKeepOnScreenCondition(
                () -> keepSplash
        );

        // Automatically dismiss splash screen

        if (keepSplash) {

            new Handler(Looper.getMainLooper())
                    .postDelayed(() -> {
                        keepSplash = false;
                    }, 1200);
        }

        setContentView(R.layout.activity_main);

        // Handle status and navigation bar spacing

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, windowInsets) -> {

                    Insets bars = windowInsets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return windowInsets;
                }
        );

        initializeViews();

        // Restore current onboarding page

        if (savedInstanceState != null) {

            currentPage = savedInstanceState.getInt(
                    "currentPage", 0
            );
        }

        updatePage();

        // Get Started / Next / Continue button

        btnGetStarted.setOnClickListener(view -> {

            if (currentPage < titles.length - 1) {

                currentPage++;

                updatePage();

            } else {

                finishOnboarding();
            }
        });

        // Skip onboarding and open login

        tvSkip.setOnClickListener(view -> {

            finishOnboarding();
        });
    }

    // Connect XML components with Java

    private void initializeViews() {

        ivOnboarding = findViewById(
                R.id.ivOnboarding
        );

        tvTitle = findViewById(
                R.id.tvTitle
        );

        tvSubtitle = findViewById(
                R.id.tvSubtitle
        );

        tvDescription = findViewById(
                R.id.tvDescription
        );

        tvFeatureLabel = findViewById(
                R.id.tvFeatureLabel
        );

        tvSkip = findViewById(
                R.id.tvSkip
        );

        btnGetStarted = findViewById(
                R.id.btnGetStarted
        );

        dots = new View[] {

                findViewById(R.id.dotOne),

                findViewById(R.id.dotTwo),

                findViewById(R.id.dotThree)
        };
    }

    // Update onboarding page content

    private void updatePage() {

        tvTitle.setText(titles[currentPage]);

        tvSubtitle.setText(subtitles[currentPage]);

        tvDescription.setText(
                descriptions[currentPage]
        );

        tvFeatureLabel.setText(
                featureLabels[currentPage]
        );

        // Display respective onboarding image

        ivOnboarding.setImageResource(
                images[currentPage]
        );

        ivOnboarding.setScaleType(
                ImageView.ScaleType.CENTER_CROP
        );

        ivOnboarding.setContentDescription(
                featureLabels[currentPage]
        );

        updateIndicators();

        // Update button text

        if (currentPage == 0) {

            btnGetStarted.setText("Get Started  →");

        } else if (currentPage == titles.length - 1) {

            btnGetStarted.setText("Continue  →");

        } else {

            btnGetStarted.setText("Next  →");
        }

        // Smooth image animation

        ivOnboarding.animate().cancel();

        ivOnboarding.setAlpha(0.3f);

        ivOnboarding.animate()
                .alpha(1f)
                .setDuration(400)
                .start();
    }

    // Update page indicator dots

    private void updateIndicators() {

        for (int i = 0; i < dots.length; i++) {

            boolean isSelected = i == currentPage;

            GradientDrawable background =
                    new GradientDrawable();

            background.setCornerRadius(
                    dpToPx(10)
            );

            background.setColor(
                    ContextCompat.getColor(
                            this,
                            isSelected
                                    ? R.color.dark_sage
                                    : R.color.beige
                    )
            );

            dots[i].setBackground(background);

            ViewGroup.LayoutParams params =
                    dots[i].getLayoutParams();

            params.width = dpToPx(
                    isSelected ? 24 : 7
            );

            params.height = dpToPx(6);

            dots[i].setLayoutParams(params);
        }
    }

    // Convert dp into pixels

    private int dpToPx(int dp) {

        return Math.round(
                dp * getResources()
                        .getDisplayMetrics().density
        );
    }

    // Complete onboarding and open LoginActivity

    private void finishOnboarding() {

        Intent intent = new Intent(
                MainActivity.this,
                LoginActivity.class
        );

        startActivity(intent);

        finish();
    }

    // Preserve current page during screen rotation

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        outState.putInt("currentPage", currentPage);

        super.onSaveInstanceState(outState);
    }
}
