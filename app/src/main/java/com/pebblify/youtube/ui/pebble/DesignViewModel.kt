package com.pebblify.youtube.ui.pebble

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pebblify.youtube.data.local.PlayerPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keeps [PebbleDesign] in step with the stored choice, for the life of the app. */
@HiltViewModel
class DesignViewModel
    @Inject
    constructor(
        preferences: PlayerPreferences,
    ) : ViewModel() {
        init {
            viewModelScope.launch {
                preferences.classicDesign.collect { PebbleDesign.classic = it }
            }
        }
    }
