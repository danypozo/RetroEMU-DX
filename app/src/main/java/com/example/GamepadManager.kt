package com.example

import android.view.KeyEvent
import android.view.MotionEvent

object GamepadManager {

    fun onKeyEvent(event: KeyEvent, onMaskChanged: (newMask: Int) -> Unit, onMenuTriggered: () -> Unit = {}): Boolean {
        return KeyMappingManager.onKeyEvent(event, onMaskChanged, onMenuTriggered)
    }

    fun onGenericMotionEvent(event: MotionEvent, onMaskChanged: (newMask: Int) -> Unit): Boolean {
        return KeyMappingManager.onGenericMotionEvent(event, onMaskChanged)
    }

    fun reset() {
        KeyMappingManager.reset()
    }
}

