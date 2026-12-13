package com.example.vestra;

import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.os.CancellationSignal;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.FirebaseNetworkException;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.Credential;
import androidx.credentials.CustomCredential;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginActivity extends AppCompatActivity {

    private TextView tabLogin, tabSignup;
    private TextView tvAuthTitle, tvAuthSubtitle;
    private TextView tvForgotPassword, tvSwitchMode;

    private LinearLayout nameContainer;
    private LinearLayout confirmContainer;

    private EditText etName, etEmail;
    private EditText etPassword, etConfirmPassword;

    private CheckBox cbShowPassword, cbKeepLoggedIn;
    private Button btnAuth, btnGoogleAuth;

    private boolean isSignup = false;
    private boolean busy = false;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login2);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.loginRoot),
                (view, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    Insets keyboard = insets.getInsets(
                            WindowInsetsCompat.Type.ime()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            Math.max(bars.bottom, keyboard.bottom)
                    );

                    return insets;
                }
        );

        initializeViews();
        auth = FirebaseAuth.getInstance();

        if (savedInstanceState != null) {

            isSignup = savedInstanceState.getBoolean(
                    "isSignup", false
            );
        }

        updateAuthMode();

        setupClickListeners();
    }

    private void initializeViews() {

        tabLogin = findViewById(R.id.tabLogin);

        tabSignup = findViewById(R.id.tabSignup);

        tvAuthTitle = findViewById(R.id.tvAuthTitle);

        tvAuthSubtitle = findViewById(R.id.tvAuthSubtitle);

        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        tvSwitchMode = findViewById(R.id.tvSwitchMode);

        nameContainer = findViewById(R.id.nameContainer);

        confirmContainer = findViewById(R.id.confirmContainer);

        etName = findViewById(R.id.etName);

        etEmail = findViewById(R.id.etEmail);

        etPassword = findViewById(R.id.etPassword);

        etConfirmPassword =
                findViewById(R.id.etConfirmPassword);

        cbShowPassword =
                findViewById(R.id.cbShowPassword);

        cbKeepLoggedIn =
                findViewById(R.id.cbKeepLoggedIn);

        btnAuth = findViewById(R.id.btnAuth);

        btnGoogleAuth = findViewById(R.id.btnGoogleAuth);
    }

    // LOGIN AND SIGNUP BUTTONS

    private void setupClickListeners() {

        tabLogin.setOnClickListener(view -> {

            isSignup = false;

            clearErrors();

            updateAuthMode();
        });

        tabSignup.setOnClickListener(view -> {

            isSignup = true;

            clearErrors();

            updateAuthMode();
        });

        tvSwitchMode.setOnClickListener(view -> {

            isSignup = !isSignup;

            clearErrors();

            updateAuthMode();
        });

        // Show and hide password

        cbShowPassword.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    if (isChecked) {

                        etPassword.setTransformationMethod(
                                HideReturnsTransformationMethod
                                        .getInstance()
                        );

                        etConfirmPassword.setTransformationMethod(
                                HideReturnsTransformationMethod
                                        .getInstance()
                        );

                    } else {

                        etPassword.setTransformationMethod(
                                PasswordTransformationMethod
                                        .getInstance()
                        );

                        etConfirmPassword.setTransformationMethod(
                                PasswordTransformationMethod
                                        .getInstance()
                        );
                    }

                    etPassword.setSelection(
                            etPassword.length()
                    );

                    etConfirmPassword.setSelection(
                            etConfirmPassword.length()
                    );
                }
        );

        // Open dashboard after validation

        btnAuth.setOnClickListener(view -> {

            if (validateInputs()) {

                authenticate();
            }
        });

        // Continue with Google

        btnGoogleAuth.setOnClickListener(view -> signInWithGoogle());

        // Forgot password

        tvForgotPassword.setOnClickListener(view -> {

            String email =
                    etEmail.getText().toString().trim();

            if (!Patterns.EMAIL_ADDRESS
                    .matcher(email).matches()) {

                etEmail.setError(
                        "Enter a valid email address"
                );

                etEmail.requestFocus();

            } else {

                resetPassword(email);
            }
        });
    }

    // SWITCH BETWEEN LOGIN AND SIGNUP

    private void updateAuthMode() {

        int white = ContextCompat.getColor(
                this, R.color.white
        );

        int charcoal = ContextCompat.getColor(
                this, R.color.charcoal
        );

        if (isSignup) {

            nameContainer.setVisibility(View.VISIBLE);

            confirmContainer.setVisibility(View.VISIBLE);

            tvForgotPassword.setVisibility(View.GONE);

            tvAuthTitle.setText(
                    "Create your account."
            );

            tvAuthSubtitle.setText(
                    "Begin your personal style journey."
            );

            btnAuth.setText("Create Account  →");

            tvSwitchMode.setText(
                    "Already have an account? Sign In"
            );

            tabSignup.setBackgroundResource(
                    R.drawable.bg_primary_button
            );

            tabSignup.setTextColor(white);

            tabLogin.setBackgroundColor(
                    Color.TRANSPARENT
            );

            tabLogin.setTextColor(charcoal);

        } else {

            nameContainer.setVisibility(View.GONE);

            confirmContainer.setVisibility(View.GONE);

            tvForgotPassword.setVisibility(View.VISIBLE);

            tvAuthTitle.setText(
                    "Welcome back."
            );

            tvAuthSubtitle.setText(
                    "Your wardrobe is waiting for you."
            );

            btnAuth.setText("Sign In  →");

            tvSwitchMode.setText(
                    "New to Vestra? Create an account"
            );

            tabLogin.setBackgroundResource(
                    R.drawable.bg_primary_button
            );

            tabLogin.setTextColor(white);

            tabSignup.setBackgroundColor(
                    Color.TRANSPARENT
            );

            tabSignup.setTextColor(charcoal);
        }

        tabLogin.setSelected(!isSignup);

        tabSignup.setSelected(isSignup);
    }

    // FORM VALIDATION

    private boolean validateInputs() {

        clearErrors();

        String name =
                etName.getText().toString().trim();

        String email =
                etEmail.getText().toString().trim();

        String password =
                etPassword.getText().toString();

        String confirmPassword =
                etConfirmPassword.getText().toString();

        if (isSignup && name.isEmpty()) {

            etName.setError("Please enter your name");

            etName.requestFocus();

            return false;
        }

        if (email.isEmpty()) {

            etEmail.setError("Please enter your email");

            etEmail.requestFocus();

            return false;
        }

        if (!Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {

            etEmail.setError("Enter a valid email address");

            etEmail.requestFocus();

            return false;
        }

        if (password.isEmpty()) {

            etPassword.setError("Please enter your password");

            etPassword.requestFocus();

            return false;
        }

        if (isSignup && password.length() < 6) {

            etPassword.setError(
                    "Password must have at least 6 characters"
            );

            etPassword.requestFocus();

            return false;
        }

        if (isSignup) {

            if (confirmPassword.isEmpty()) {

                etConfirmPassword.setError(
                        "Please confirm your password"
                );

                etConfirmPassword.requestFocus();

                return false;
            }

            if (!password.equals(confirmPassword)) {

                etConfirmPassword.setError(
                        "Passwords do not match"
                );

                etConfirmPassword.requestFocus();

                return false;
            }
        }

        return true;
    }

    // FIREBASE AUTHENTICATION

    private void authenticate() {
        if (busy) return;

        final String email = etEmail.getText().toString().trim();
        final String password = etPassword.getText().toString();
        final String name = etName.getText().toString().trim();

        setBusy(true);

        if (isSignup) {
            auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (isFinishing() || isDestroyed()) return;
                        if (!task.isSuccessful()) {
                            setBusy(false);
                            showAuthError(task.getException());
                            return;
                        }

                        FirebaseUser user = auth.getCurrentUser();
                        if (user == null) {
                            setBusy(false);
                            notifyUser("Account created. Please sign in.");
                            return;
                        }

                        UserProfileChangeRequest profile =
                                new UserProfileChangeRequest.Builder()
                                        .setDisplayName(name)
                                        .build();

                        user.updateProfile(profile)
                                .addOnCompleteListener(profileTask -> {
                                    if (isFinishing() || isDestroyed()) return;
                                    setBusy(false);
                                    if (!profileTask.isSuccessful()) {
                                        notifyUser("Account created. Name could not be saved yet.");
                                    } else {
                                        notifyUser("Account created successfully");
                                    }
                                    saveKeepLoggedInPreference();
                                    openHome();
                                });
                    });
        } else {
            auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (isFinishing() || isDestroyed()) return;
                        setBusy(false);
                        if (task.isSuccessful()) {
                            notifyUser("Signed in successfully");
                            saveKeepLoggedInPreference();
                            openHome();
                        } else {
                            showAuthError(task.getException());
                        }
                    });
        }
    }

    private void saveKeepLoggedInPreference() {
        boolean keepLoggedIn = cbKeepLoggedIn != null && cbKeepLoggedIn.isChecked();
        getSharedPreferences("VestraAuthPrefs", MODE_PRIVATE)
                .edit()
                .putBoolean("keep_logged_in", keepLoggedIn)
                .apply();
    }

    private void signInWithGoogle() {
        if (busy) return;
        setBusy(true);

        int resId = getResources().getIdentifier("default_web_client_id", "string", getPackageName());
        String serverClientId = resId != 0 ? getString(resId) : "";

        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId.isEmpty() ? "YOUR_WEB_CLIENT_ID" : serverClientId)
                .setAutoSelectEnabled(false)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build();

        CredentialManager credentialManager = CredentialManager.create(this);

        credentialManager.getCredentialAsync(
                this,
                request,
                new CancellationSignal(),
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        if (isFinishing() || isDestroyed()) return;
                        Credential credential = result.getCredential();
                        if (credential instanceof CustomCredential &&
                                ((CustomCredential) credential).getType().equals(GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)) {
                            try {
                                GoogleIdTokenCredential googleIdTokenCredential =
                                        GoogleIdTokenCredential.createFrom(((CustomCredential) credential).getData());
                                String googleIdToken = googleIdTokenCredential.getIdToken();
                                authenticateWithGoogleToken(googleIdToken);
                            } catch (Exception e) {
                                setBusy(false);
                                notifyUser("Failed to parse Google credentials.");
                            }
                        } else {
                            setBusy(false);
                            notifyUser("Unexpected credential type received.");
                        }
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        if (isFinishing() || isDestroyed()) return;
                        setBusy(false);
                        if (e instanceof GetCredentialCancellationException) {
                            return;
                        }
                        notifyUser("Google Sign-In failed: " + e.getMessage());
                    }
                }
        );
    }

    private void authenticateWithGoogleToken(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        auth.signInWithCredential(credential)
                .addOnCompleteListener(task -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false);
                    if (task.isSuccessful()) {
                        FirebaseUser user = auth.getCurrentUser();
                        if (user != null) {
                            UserStorageManager.ensureUserStorageAndMigrate(this, user.getUid());
                        }
                        notifyUser("Signed in with Google successfully");
                        saveKeepLoggedInPreference();
                        openHome();
                    } else {
                        showAuthError(task.getException());
                    }
                });
    }

    private void resetPassword(String email) {
        if (busy) return;
        setBusy(true);

        auth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false);
                    if (task.isSuccessful()) {
                        notifyUser("If an account exists, check your email for a reset link.");
                    } else if (task.getException() instanceof FirebaseNetworkException) {
                        notifyUser("Check your internet connection and try again.");
                    } else {
                        notifyUser("Unable to request password reset. Please try again.");
                    }
                });
    }

    private void setBusy(boolean loading) {
        busy = loading;
        btnAuth.setEnabled(!loading);
        btnGoogleAuth.setEnabled(!loading);
        tabLogin.setEnabled(!loading);
        tabSignup.setEnabled(!loading);
        tvSwitchMode.setEnabled(!loading);
        tvForgotPassword.setEnabled(!loading);
        etName.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
        etConfirmPassword.setEnabled(!loading);
        cbShowPassword.setEnabled(!loading);
        cbKeepLoggedIn.setEnabled(!loading);
        if (loading) {
            btnAuth.setText("Please wait...");
        } else {
            updateAuthMode();
        }
    }

    private void showAuthError(Exception error) {
        if (error instanceof FirebaseNetworkException) {
            notifyUser("Check your internet connection and try again.");
        } else if (error instanceof FirebaseAuthWeakPasswordException) {
            etPassword.setError("Please choose a stronger password.");
        } else if (error instanceof FirebaseAuthUserCollisionException) {
            notifyUser("Unable to create account. Try signing in or resetting your password.");
        } else {
            notifyUser(isSignup
                    ? "Unable to create account. Please check your details and try again."
                    : "Unable to sign in. Check your email and password and try again.");
        }
    }

    private void notifyUser(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // OPEN HOME DASHBOARD

    private void openHome() {

        if (auth.getCurrentUser() == null) return;

        Intent intent = new Intent(
                LoginActivity.this,
                HomeActivity.class
        );

        etPassword.setText("");

        etConfirmPassword.setText("");

        startActivity(intent);

        finish();
    }

    private void clearErrors() {

        etName.setError(null);

        etEmail.setError(null);

        etPassword.setError(null);

        etConfirmPassword.setError(null);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        outState.putBoolean("isSignup", isSignup);

        super.onSaveInstanceState(outState);
    }
}
