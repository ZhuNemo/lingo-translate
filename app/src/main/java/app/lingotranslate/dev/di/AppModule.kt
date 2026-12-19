package app.lingotranslate.dev.di

import app.lingotranslate.dev.ui.viewmodel.AppViewModel
import app.lingotranslate.dev.ui.viewmodel.DictionaryViewModel
import app.lingotranslate.dev.ui.viewmodel.HomeViewModel
import app.lingotranslate.dev.ui.viewmodel.ReviewViewModel
import app.lingotranslate.dev.ui.viewmodel.SettingsViewModel
import app.lingotranslate.dev.ui.viewmodel.TranslateViewModel
import app.lingotranslate.dev.ui.viewmodel.VocabularyViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    viewModel { AppViewModel(get(), get(), get()) }
    viewModel { HomeViewModel(get(), get()) }
    viewModel { TranslateViewModel(get(), get(), get()) }
    viewModel { VocabularyViewModel(get()) }
    viewModel { DictionaryViewModel(get()) }
    viewModel { ReviewViewModel(get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get()) }
}
