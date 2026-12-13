package com.example.vestra;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.WebViewAssetLoader;

public class WebView3DActivity extends AppCompatActivity {
    private WebView webView;
    private WebViewAssetLoader assetLoader;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_web_view_3d);

        webView = findViewById(R.id.webView);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);

        assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        webView.setWebViewClient(new LocalClient(assetLoader));

        // Load via HTTPS appassets origin
        webView.loadUrl("https://appassets.androidplatform.net/assets/dressing_room.html");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnReset).setOnClickListener(v -> 
            webView.evaluateJavascript("setGarmentColor('top', 0.35, 0.42, 0.33); setGarmentColor('bottom', 0.20, 0.22, 0.25);", null)
        );

        findViewById(R.id.tabCategoryTop).setOnClickListener(v -> 
            webView.evaluateJavascript("setGarmentColor('top', 0.35, 0.42, 0.33);", null)
        );
        findViewById(R.id.tabCategoryBottom).setOnClickListener(v -> 
            webView.evaluateJavascript("setGarmentColor('bottom', 0.20, 0.22, 0.25);", null)
        );
        findViewById(R.id.tabCategoryShoes).setOnClickListener(v -> 
            webView.evaluateJavascript("setGarmentColor('shoes', 0.95, 0.95, 0.95);", null)
        );
    }

    private static class LocalClient extends WebViewClient {
        private final WebViewAssetLoader mAssetLoader;

        LocalClient(WebViewAssetLoader assetLoader) {
            mAssetLoader = assetLoader;
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            return mAssetLoader.shouldInterceptRequest(request.getUrl());
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
