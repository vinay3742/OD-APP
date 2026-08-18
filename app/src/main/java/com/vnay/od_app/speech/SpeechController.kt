package com.vnay.od_app.speech

interface SpeechController {
    fun speak(text: String)
    fun stop()
    fun release()
}
