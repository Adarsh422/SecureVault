package com.securevault.app

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController

class PinFragment : Fragment(R.layout.fragment_pin) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Temporary test navigation
        view.setOnClickListener {
            findNavController().navigate(
                R.id.action_pinFragment_to_vaultFragment
            )
        }
    }
}