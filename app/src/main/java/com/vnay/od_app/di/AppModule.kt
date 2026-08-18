package com.vnay.od_app.di

import com.vnay.od_app.data.settings.DataStoreSettingsRepository
import com.vnay.od_app.data.settings.SettingsRepository
import com.vnay.od_app.detection.LiteRtObjectDetector
import com.vnay.od_app.detection.ObjectDetector
import com.vnay.od_app.presentation.viewmodel.CameraViewModel
import com.vnay.od_app.presentation.viewmodel.SettingsViewModel
import com.vnay.od_app.speech.AndroidTtsSpeechController
import com.vnay.od_app.speech.SpeechAnnouncementPolicy
import com.vnay.od_app.speech.SpeechController
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<SettingsRepository> { DataStoreSettingsRepository(androidContext()) }
    single<ObjectDetector> { LiteRtObjectDetector(androidContext(), get()) }
    single<SpeechController> { AndroidTtsSpeechController(androidContext()) }
    single { SpeechAnnouncementPolicy(get()) }
    viewModel { CameraViewModel(get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get()) }
}
