package pt.nesthub.tablet.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import pt.nesthub.tablet.di.AppContainer
import pt.nesthub.tablet.presentation.home.HomeViewModel

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        when {
            modelClass.isAssignableFrom(HubViewModel::class.java) ->
                HubViewModel(
                    container.settingsRepository,
                    container.weatherRepository,
                    container.calendarRepository,
                    container.mediaRepository,
                    container.alarmsRepository,
                    container.reminderRepository,
                ) as T
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(container.homeUiBinder) as T
            else -> throw IllegalArgumentException("ViewModel desconhecido: ${modelClass.name}")
        }
}