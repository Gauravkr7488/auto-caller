package com.example.auto_caller

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.auto_caller.ui.theme.AutocallerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutocallerTheme {
                CallApp()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CallApp() {
    Call(
        modifier = Modifier
            .fillMaxSize()
            .wrapContentSize(Alignment.Center)
    )
}

@Composable
fun Call(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    var phoneNumber by remember { mutableStateOf("") }
    var selectedAudio by remember { mutableStateOf<Uri?>(null) }

    // Compose permission launchers
    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCallWithAudio(context as Activity, phoneNumber, selectedAudio)
        } else {
            Toast.makeText(context, "CALL_PHONE permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    val phoneStatePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCallWithAudio(context as Activity, phoneNumber, selectedAudio)
        } else {
            Toast.makeText(context, "READ_PHONE_STATE permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isPreview) {
            CallAudioPicker(activity = context as ComponentActivity) {
                selectedAudio = it
            }
        }

        OutlinedTextField(
            value = phoneNumber,
            onValueChange = { phoneNumber = it },
            label = { Text("Phone Number") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Button(onClick = {
            when {
                ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED -> {
                    callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                }
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED -> {
                    phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                }
                else -> {
                    startCallWithAudio(context as Activity, phoneNumber, selectedAudio)
                }
            }
        }) {
            Text(stringResource(R.string.call))
        }
    }
}

@Composable
fun CallAudioPicker(activity: ComponentActivity, onAudioPicked: (Uri) -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { onAudioPicked(it) }
        }
    )

    Button(onClick = {
        launcher.launch(arrayOf("audio/*"))
    }) {
        Text("Select Audio")
    }
}

fun startCallWithAudio(activity: Activity, phoneNumber: String, audioUri: Uri?) {
    val telephonyManager = activity.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    @Suppress("DEPRECATION")
    val listener = object : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, incomingNumber: String?) {
            super.onCallStateChanged(state, incomingNumber)
            if (state == TelephonyManager.CALL_STATE_OFFHOOK) {
                enableSpeaker(activity)
                audioUri?.let { playAudioFromUri(activity, it) }
                telephonyManager.listen(this, PhoneStateListener.LISTEN_NONE)
            }
        }
    }

    telephonyManager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
    startCall(activity, phoneNumber)
}

fun startCall(activity: Activity, phoneNumber: String) {
    val intent = Intent(Intent.ACTION_CALL).apply {
        data = "tel:$phoneNumber".toUri()
    }
    activity.startActivity(intent)
}

fun enableSpeaker(context: Context) {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
    audioManager.isSpeakerphoneOn = true
}

fun playAudioFromUri(context: Context, uri: Uri) {
    val mediaPlayer = MediaPlayer().apply {
        setDataSource(context, uri)
        isLooping = false
        prepare()
        start()
    }
}
