package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.screens.VoiceCoachEventReducer
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishWarmCoral
import com.example.util.VapiSdkConfig
import org.json.JSONObject

private const val TAG = "VapiWebVoice"

/**
 * Embedded HD Voice WebView bridge.
 *
 * Security model:
 * - Static HTML/JS contains ZERO credentials.
 * - `BuildConfig.VAPI_API_KEY` (from Google AI Studio Secrets) is resolved exclusively in Kotlin
 *   via [VapiSdkConfig.resolvePublicApiKey] and injected into `window.initNourishVapi(...)` inside
 *   memory at runtime only when a call starts.
 * - Uses the pre-configured [VapiSdkConfig.ASSISTANT_ID] instead of an inline third-party model block
 *   so connections don't fail on missing inline LLM provider keys.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VapiWebVoicePanel(
    userContextSummary: String,
    isConnecting: Boolean,
    isActive: Boolean,
    statusMessage: String,
    errorMessage: String?,
    hasRecordPermission: Boolean,
    connectAttemptId: Int = 0,
    showTurnVoiceFallback: Boolean = false,
    onSwitchToTurnVoice: () -> Unit = {},
    onCallStarted: () -> Unit,
    onCallEnded: () -> Unit,
    onTranscript: (role: String, text: String) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val publicApiKey = remember { VapiSdkConfig.resolvePublicApiKey() }
    val assistantId = remember { VapiSdkConfig.ASSISTANT_ID }
    val isSecretConfigured = publicApiKey != null
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPageReady by remember { mutableStateOf(false) }
    var isSdkLoaded by remember { mutableStateOf(false) }
    var lastStartedAttemptId by remember { mutableIntStateOf(-1) }

    // Keep reference to clean up WebView cleanly on unmount
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.evaluateJavascript("window.stopNourishVapi && window.stopNourishVapi();", null)
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    // Only start the session when isConnecting && !isActive for a new connectAttemptId.
    // This prevents restarting/killing an active call when isConnecting flips to false on call-start.
    LaunchedEffect(isConnecting, isActive, isPageReady, isSecretConfigured, hasRecordPermission, connectAttemptId) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!isPageReady) return@LaunchedEffect
        if (isConnecting && !isActive && publicApiKey != null && hasRecordPermission) {
            if (lastStartedAttemptId != connectAttemptId) {
                lastStartedAttemptId = connectAttemptId
                val quotedKey = JSONObject.quote(publicApiKey)
                val quotedAssistantId = JSONObject.quote(assistantId)
                val quotedUserContext = JSONObject.quote(userContextSummary)
                wv.evaluateJavascript(
                    "window.initNourishVapi($quotedKey, $quotedAssistantId, $quotedUserContext);",
                    null
                )
            }
        } else if (!isConnecting && !isActive && lastStartedAttemptId != -1) {
            lastStartedAttemptId = -1
            wv.evaluateJavascript("window.stopNourishVapi && window.stopNourishVapi();", null)
        }
    }

    val hasError = !errorMessage.isNullOrBlank()
    val headerLabel = when {
        !isSecretConfigured -> "HD Voice Temporarily Unavailable"
        hasError -> "HD Voice Connection Issue"
        isActive -> "HD Voice Connected"
        isConnecting -> "Connecting HD Voice..."
        isSdkLoaded -> "Engine Loaded · Ready to Connect"
        else -> "Preparing HD Voice..."
    }
    val headerAccent = when {
        !isSecretConfigured -> NourishPapaya
        hasError -> NourishWarmCoral
        isActive -> NourishNeonMint
        isConnecting -> NourishElectricTeal
        isSdkLoaded -> NourishMint
        else -> NourishMuted
    }
    val borderColor = when {
        !isSecretConfigured -> NourishPapaya.copy(alpha = 0.5f)
        hasError -> NourishWarmCoral.copy(alpha = 0.55f)
        isActive -> NourishNeonMint.copy(alpha = 0.45f)
        else -> NourishLine
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vapi_voice_panel")
            .clip(RoundedCornerShape(12.dp))
            .background(NourishDeep2)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                when {
                    isConnecting -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = NourishElectricTeal,
                            strokeWidth = 2.dp
                        )
                    }
                    hasError -> {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "HD Voice Error",
                            tint = NourishWarmCoral,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    !isSecretConfigured -> {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "HD Voice Unavailable",
                            tint = NourishPapaya,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "HD Voice Status",
                            tint = headerAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = headerLabel,
                    color = headerAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isSecretConfigured) {
                statusMessage
            } else {
                "Live HD voice sessions are currently unavailable in this build. Please use Turn Voice or Live Stream."
            },
            color = NourishOat.copy(alpha = 0.85f),
            fontSize = 11.sp,
            lineHeight = 15.sp,
            modifier = Modifier.testTag("vapi_status_text")
        )

        if (hasError) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorMessage.orEmpty(),
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                modifier = Modifier.testTag("live_voice_error")
            )
            if (showTurnVoiceFallback) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(NourishDeep)
                        .border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), CircleShape)
                        .clickable { onSwitchToTurnVoice() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("switch_to_turn_voice_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Switch to Turn Voice",
                        tint = NourishNeonMint,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Use Turn Voice instead",
                        color = NourishNeonMint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Hidden 1dp WebView host for live HD audio channel
        if (isSecretConfigured) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp),
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewRef = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.allowFileAccess = false

                        val bridge = object {
                            @JavascriptInterface
                            fun onEvent(type: String, payload: String) {
                                post {
                                    when (type) {
                                        "sdk-loaded" -> isSdkLoaded = true
                                        "call-start" -> onCallStarted()
                                        "call-end" -> onCallEnded()
                                        "transcript" -> {
                                            runCatching {
                                                val obj = JSONObject(payload)
                                                val role = obj.optString("role", "assistant")
                                                val text = obj.optString("text", "").trim()
                                                if (text.isNotEmpty()) onTranscript(role, text)
                                            }
                                        }
                                        "error" -> {
                                            Log.e(TAG, "HD Voice JS bridge error: $payload")
                                            onError(
                                                VoiceCoachEventReducer.sanitizeVoiceErrorMessage(
                                                    payload.ifBlank { "Unable to connect live voice channel." }
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        addJavascriptInterface(bridge, "NourishVapiBridge")

                        webChromeClient = object : WebChromeClient() {
                            override fun onPermissionRequest(request: PermissionRequest?) {
                                val req = request ?: return
                                post {
                                    val audioRequested = req.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                                    val grantedNow = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (audioRequested && grantedNow) {
                                        req.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                                    } else {
                                        Log.w(TAG, "Denied WebView mic request (audioRequested=$audioRequested, granted=$grantedNow)")
                                        req.deny()
                                    }
                                }
                            }

                            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                val msg = consoleMessage ?: return false
                                when (msg.messageLevel()) {
                                    ConsoleMessage.MessageLevel.ERROR ->
                                        Log.e(TAG, "[WebView] ${msg.message()} (${msg.sourceId()}:${msg.lineNumber()})")
                                    ConsoleMessage.MessageLevel.WARNING ->
                                        Log.w(TAG, "[WebView] ${msg.message()}")
                                    else ->
                                        Log.d(TAG, "[WebView] ${msg.message()}")
                                }
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                isPageReady = true
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    Log.e(TAG, "WebView main frame error: ${error?.description} (${error?.errorCode})")
                                }
                            }
                        }

                        loadDataWithBaseURL(
                            "https://localhost",
                            VAPI_WEB_HOST_HTML,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                }
            )
        } else {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Voice channel standby — tap Turn Voice or Live Stream to continue.",
                color = NourishMuted,
                fontSize = 10.sp
            )
        }
    }
}

private const val VAPI_WEB_HOST_HTML = """
<!doctype html>
<html>
<head><meta charset="utf-8"><title>Nourish HD Voice</title></head>
<body style="margin:0;background:transparent;">
<script type="module">
let vapiInstance = null;
let vapiModulePromise = null;

function extractErrorMessage(err) {
  if (err == null) return 'Voice session failed';
  if (typeof err === 'string') {
    const trimmed = err.trim();
    return trimmed && trimmed !== '[object Object]' ? trimmed : 'Voice session failed';
  }
  if (err instanceof Error && err.message) {
    return String(err.message);
  }
  if (typeof err === 'object') {
    if (typeof err.message === 'string' && err.message.trim() && err.message !== '[object Object]') {
      return err.message.trim();
    }
    if (err.error) {
      const nested = extractErrorMessage(err.error);
      if (nested && nested !== 'Voice session failed') return nested;
    }
    if (typeof err.errorMsg === 'string' && err.errorMsg.trim()) return err.errorMsg.trim();
    if (typeof err.msg === 'string' && err.msg.trim()) return err.msg.trim();
    if (typeof err.reason === 'string' && err.reason.trim()) return err.reason.trim();
    if (typeof err.detail === 'string' && err.detail.trim()) return err.detail.trim();
    try {
      const serialized = JSON.stringify(err);
      if (serialized && serialized !== '{}') return serialized.slice(0, 260);
    } catch (_) {}
  }
  return 'Voice session failed';
}

function emit(type, payload) {
  try {
    if (window.NourishVapiBridge && typeof window.NourishVapiBridge.onEvent === 'function') {
      window.NourishVapiBridge.onEvent(type, payload == null ? '' : String(payload));
    }
  } catch (_) {}
}

async function loadVapiCtor() {
  if (!vapiModulePromise) {
    vapiModulePromise = import('https://esm.sh/@vapi-ai/web')
      .then((mod) => {
        const Ctor = mod.default || mod.Vapi || mod;
        emit('sdk-loaded', 'ready');
        return Ctor;
      })
      .catch((err) => {
        console.error('[HD Voice] Failed loading voice module:', err);
        vapiModulePromise = null;
        throw err;
      });
  }
  return vapiModulePromise;
}

window.initNourishVapi = async function(publicApiKey, assistantId, userContextSummary) {
  try {
    if (!publicApiKey) {
      emit('error', 'Live voice service is unavailable.');
      return;
    }
    if (!assistantId) {
      emit('error', 'Voice assistant profile is unavailable.');
      return;
    }
    if (!navigator.mediaDevices || typeof navigator.mediaDevices.getUserMedia !== 'function') {
      emit('error', 'Microphone audio capture is not supported in this browser view.');
      return;
    }

    const VapiCtor = await loadVapiCtor();
    if (vapiInstance) {
      try { await vapiInstance.stop(); } catch (_) {}
      vapiInstance = null;
    }

    vapiInstance = new VapiCtor(publicApiKey);
    vapiInstance.on('call-start', () => emit('call-start', ''));
    vapiInstance.on('call-end', () => emit('call-end', ''));
    vapiInstance.on('error', (err) => {
      console.error('[HD Voice] Runtime session error:', err);
      emit('error', extractErrorMessage(err));
    });
    vapiInstance.on('message', (msg) => {
      if (msg && msg.type === 'transcript' && msg.transcriptType === 'final' && msg.transcript) {
        emit('transcript', JSON.stringify({
          role: msg.role || 'assistant',
          text: msg.transcript
        }));
      }
    });

    // Use the configured assistant ID (not inline third-party LLM model config)
    await vapiInstance.start(assistantId);
  } catch (e) {
    console.error('[HD Voice] Failed starting voice session:', e);
    emit('error', extractErrorMessage(e));
  }
};

window.stopNourishVapi = async function() {
  if (vapiInstance) {
    try { await vapiInstance.stop(); } catch (_) {}
    vapiInstance = null;
  }
};

// Pre-warm module silently without opening microphone
loadVapiCtor().catch(() => {});
</script>
</body>
</html>
"""
