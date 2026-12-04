package com.moxietech.family_tree

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import com.moxietech.family_tree.android.FamilyTreeAndroid
import com.moxietech.family_tree.android.FamilyTreeAndroidApp
import com.moxietech.family_tree.auth.NativeAppConfig

/**
 * FT-020: keeps the app's session, API client and controller across configuration changes;
 * they live as long as the activity's task.
 */
class FamilyTreeViewModel(application: Application) : AndroidViewModel(application) {
    val app = FamilyTreeAndroid(
        context = application,
        settings = NativeAppConfig(
            issuer = BuildConfig.OIDC_ISSUER,
            clientId = BuildConfig.OIDC_CLIENT_ID,
            apiBaseUrl = BuildConfig.API_BASE_URL,
            redirectUri = BuildConfig.OAUTH_REDIRECT_URI,
        ),
        scope = viewModelScope,
    )
}

/**
 * The Android entry point (FT-020): mounts the shared app and forwards the platform events
 * to [FamilyTreeAndroid]: the sign-in redirect, resumes, the Back button, the photo
 * picker and the camera. No feature code lives here.
 */
class MainActivity : ComponentActivity() {
    private val model: FamilyTreeViewModel by viewModels()

    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        model.app.onPhotoPicked(uri)
    }

    // FT-023: the system camera app writes the photo to the app's private file; no camera permission.
    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        model.app.onPhotoTaken(saved)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = model.app
        app.attach(
            this,
            launchPicker = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            launchCamera = { target -> camera.launch(target) },
        )
        // A recreated activity (after a configuration change or process death) gets its
        // original intent again: only a first launch can carry a redirect to finish.
        app.start(if (savedInstanceState == null) intent?.data else null)
        // FT-117: enabled only while the app has something to close or a route to go back to,
        // so otherwise the system's predictive Back (the back-to-home preview) leaves the app.
        val back = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                if (app.onBack()) return
                // Nothing left after all: leave the app as usual.
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        }
        onBackPressedDispatcher.addCallback(this, back)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { app.backAvailable.collect { back.isEnabled = it } }
        }
        setContent { FamilyTreeAndroidApp(app) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        model.app.onNewIntent(intent.data)
    }

    override fun onResume() {
        super.onResume()
        model.app.onResumed()
    }

    override fun onDestroy() {
        model.app.detach(this)
        super.onDestroy()
    }
}
