package com.mohammedaqeel.sarfit;

import android.annotation.SuppressLint;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * Plays a "how to perform this exercise" video without ever leaving SARFIT or
 * handing off to the YouTube app / Chrome. It embeds YouTube's iframe player
 * and uses YouTube's built-in "search as a playlist" mode (listType=search)
 * so the top matching tutorial starts playing automatically inside our WebView.
 */
public class VideoActivity extends AppCompatActivity {

    public static final String EXTRA_EXERCISE_NAME = "exercise_name";
    public static final String EXTRA_MUSCLE_NAME = "muscle_name";

    private WebView webView;
    private FrameLayout fullscreenContainer;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video);

        String exerciseName = getIntent().getStringExtra(EXTRA_EXERCISE_NAME);
        String muscleName = getIntent().getStringExtra(EXTRA_MUSCLE_NAME);
        if (exerciseName == null) exerciseName = "";

        TextView tvTitle = findViewById(R.id.tvVideoTitle);
        TextView tvBack = findViewById(R.id.tvVideoBack);
        TextView tvHint = findViewById(R.id.tvVideoHint);
        final ProgressBar progress = findViewById(R.id.videoProgress);
        webView = findViewById(R.id.webViewVideo);

        tvTitle.setText("How to: " + exerciseName);
        tvHint.setText("Playing \"" + exerciseName + "\" form tutorial inside SARFIT");

        tvBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        String query = exerciseName + " " + (muscleName != null ? muscleName : "") + " proper form exercise tutorial";
        String encodedQuery;
        try {
            encodedQuery = URLEncoder.encode(query.trim(), "UTF-8");
        } catch (UnsupportedEncodingException e) {
            encodedQuery = Uri.encode(query.trim());
        }

        String embedUrl = "https://www.youtube.com/embed?listType=search&list=" + encodedQuery
                + "&autoplay=1&playsinline=1&rel=0";

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Keep every navigation inside our WebView; never hand off to
                // Chrome or the YouTube app.
                view.loadUrl(request.getUrl().toString());
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progress.setVisibility(View.GONE);
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel();
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    onHideCustomView();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                fullscreenContainer = new FrameLayout(VideoActivity.this);
                fullscreenContainer.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                fullscreenContainer.addView(customView);
                ((ViewGroup) getWindow().getDecorView()).addView(fullscreenContainer);
            }

            @Override
            public void onHideCustomView() {
                if (customView == null) return;
                ((ViewGroup) getWindow().getDecorView()).removeView(fullscreenContainer);
                customView = null;
                fullscreenContainer = null;
                if (customViewCallback != null) customViewCallback.onCustomViewHidden();
            }
        });

        webView.loadUrl(embedUrl);
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            webView.getWebChromeClient().onHideCustomView();
            return;
        }
        if (webView != null) {
            webView.destroy();
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
