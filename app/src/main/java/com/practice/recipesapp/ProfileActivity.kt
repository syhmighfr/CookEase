package com.practice.recipesapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.practice.recipesapp.databinding.ActivityProfileBinding

class ProfileActivity : AppCompatActivity() {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private lateinit var binding: ActivityProfileBinding
    private lateinit var uid: String
    private var listener: ListenerRegistration? = null
    private var edited = false
    private var saving = false
    private var settingText = false
    private val profile by lazy {
        FirebaseFirestore.getInstance().collection("users").document(uid)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = auth.currentUser ?: return finish()
        uid = user.uid
        if (savedInstanceState != null && savedInstanceState.getString("uid") != uid) return finish()

        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.back.setOnClickListener { finish() }
        binding.email.text = user.email
        binding.displayName.isSaveEnabled = false
        binding.displayName.setText(savedInstanceState?.getString("draft") ?: user.displayName)
        edited = savedInstanceState?.containsKey("draft") == true
        binding.displayName.doAfterTextChanged {
            if (!settingText) {
                edited = true
                binding.nameField.error = null
                binding.status.setText(R.string.profile_help)
            }
        }
        binding.save.setOnClickListener { saveProfile() }
    }

    override fun onStart() {
        super.onStart()
        if (!::uid.isInitialized || auth.currentUser?.uid != uid) return finish()
        listener = profile.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (auth.currentUser?.uid != uid) return@addSnapshotListener finish()
            if (error != null || snapshot == null) {
                binding.status.setText(R.string.profile_cache)
                return@addSnapshotListener
            }
            if (!edited && !saving) {
                settingText = true
                binding.displayName.setText(initialName(
                    snapshot.get("displayName") as? String, auth.currentUser?.displayName
                ))
                settingText = false
            }
            if (!saving) {
                binding.status.setText(when {
                    snapshot.metadata.hasPendingWrites() -> R.string.profile_pending
                    snapshot.metadata.isFromCache -> R.string.profile_cache
                    edited || !snapshot.exists() -> R.string.profile_help
                    else -> R.string.profile_current
                })
            }
        }
    }

    private fun saveProfile() {
        if (auth.currentUser?.uid != uid) return finish()
        val name = profileName(binding.displayName.text.toString())
        if (name == null) {
            binding.nameField.error = getString(R.string.profile_invalid)
            return
        }
        saving = true
        binding.save.isEnabled = false
        binding.displayName.isEnabled = false
        binding.status.setText(R.string.profile_pending)
        val fields = mapOf("displayName" to name, "updatedAt" to FieldValue.serverTimestamp())
        profile.set(fields, SetOptions.merge()).addOnCompleteListener { task ->
            if (isDestroyed || isFinishing || auth.currentUser?.uid != uid) return@addOnCompleteListener
            saving = false
            binding.save.isEnabled = true
            binding.displayName.isEnabled = true
            if (task.isSuccessful) {
                binding.displayName.setText(name)
                edited = false
                binding.status.setText(R.string.profile_saved)
            } else {
                binding.status.setText(R.string.profile_error)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!::uid.isInitialized) return
        outState.putString("uid", uid)
        if (edited) outState.putString("draft", binding.displayName.text.toString())
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }
}
