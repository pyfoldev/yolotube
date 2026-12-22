package com.github.libretube.yolo

import android.app.KeyguardManager
import android.os.Bundle
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.getSystemService
import com.github.libretube.R
import com.github.libretube.databinding.ActivityLockBinding
import com.github.libretube.ui.base.BaseActivity

class LockActivity : BaseActivity() {
    private val confirmCredentials =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) unlockAndFinish()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val binding = ActivityLockBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.unlock.setOnClickListener { askForCredentials() }

        // going back must not reveal the locked activity below
        onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) }

        if (savedInstanceState == null) askForCredentials()
    }

    private fun askForCredentials() {
        @Suppress("DEPRECATION")
        val intent = getSystemService<KeyguardManager>()?.createConfirmDeviceCredentialIntent(
            getString(R.string.app_name),
            getString(R.string.yolo_lock_prompt)
        )
        // there's nothing to unlock with if the screen lock of the device has been removed
        if (intent == null) unlockAndFinish() else confirmCredentials.launch(intent)
    }

    private fun unlockAndFinish() {
        AppLock.unlock()
        finish()
    }
}
