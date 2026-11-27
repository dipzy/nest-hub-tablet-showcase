package pt.nesthub.tablet.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.nesthub.tablet.data.alarms.AlarmsRepository
import pt.nesthub.tablet.data.reminders.Reminder
import pt.nesthub.tablet.data.reminders.ReminderRepository
import pt.nesthub.tablet.data.calendar.CalendarRepository
import pt.nesthub.tablet.data.media.MediaRepository
import pt.nesthub.tablet.data.settings.SettingsRepository
import pt.nesthub.tablet.data.weather.WeatherRepository
import pt.nesthub.tablet.domain.model.AlarmItem
import pt.nesthub.tablet.domain.model.CalendarEvent
import pt.nesthub.tablet.domain.model.GeocodingResult
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.domain.model.NowPlaying
import pt.nesthub.tablet.domain.model.TimerItem
import pt.nesthub.tablet.domain.model.UserSettings
import pt.nesthub.tablet.domain.model.WeatherLocation
import pt.nesthub.tablet.domain.model.WeatherSnapshot

enum class HubScreen { ONBOARDING, AMBIENT, DASHBOARD, SETTINGS, HELP }

enum class DashboardTab { YOUR_DAY, CALENDAR, HOME, MEDIA, CLOCK }

data class HubUiState(
    val screen: HubScreen = HubScreen.AMBIENT,
    val dashboardTab: DashboardTab = DashboardTab.YOUR_DAY,
    val settings: UserSettings = UserSettings(),
    val weather: WeatherSnapshot? = null,
    val weatherLoading: Boolean = false,
    val weatherError: String? = null,
    val calendarEvents: List<CalendarEvent> = emptyList(),
    val calendarPermissionGranted: Boolean = false,
    val calendarWriteGranted: Boolean = false,
    val calendarFeedback: String? = null,
    val nowPlaying: NowPlaying? = null,
    val notificationAccessGranted: Boolean = false,
    val alarms: List<AlarmItem> = emptyList(),
    val timers: List<TimerItem> = emptyList(),
    val citySearchQuery: String = "",
    val citySearchResults: List<GeocodingResult> = emptyList(),
    val nightDimActive: Boolean = false,
    val reminders: List<Reminder> = emptyList(),
)

class HubViewModel(
    private val settingsRepository: SettingsRepository,
    private val weatherRepository: WeatherRepository,
    private val calendarRepository: CalendarRepository,
    private val mediaRepository: MediaRepository,
    private val alarmsRepository: AlarmsRepository,
    private val reminderRepository: ReminderRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HubUiState())
    val uiState: StateFlow<HubUiState> = _uiState.asStateFlow()

    private var inactivityJob: Job? = null

    val settingsFlow =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { state ->
                    val screen =
                        when {
                            !settings.onboardingCompleted -> HubScreen.ONBOARDING
                            state.screen == HubScreen.ONBOARDING -> HubScreen.DASHBOARD
                            else -> state.screen
                        }
                    state.copy(
                        settings = settings,
                        nightDimActive = settings.nightModeDimEnabled,
                        screen = screen,
                    )
                }
                refreshWeather(settings.weatherLocation)
            }
        }
        viewModelScope.launch {
            alarmsRepository.alarms.collect { alarms ->
                _uiState.update { it.copy(alarms = alarms) }
            }
        }
        viewModelScope.launch {
            alarmsRepository.timers.collect { timers ->
                _uiState.update { it.copy(timers = timers) }
            }
        }
        viewModelScope.launch {
            reminderRepository.active.collect { list ->
                _uiState.update { it.copy(reminders = list) }
            }
        }
        viewModelScope.launch {
            combine(settingsFlow, mediaRepository.nowPlaying) { settings, nowPlaying ->
                settings to nowPlaying
            }.collect { (_, nowPlaying) ->
                _uiState.update {
                    it.copy(
                        nowPlaying = nowPlaying,
                        notificationAccessGranted = mediaRepository.isNotificationAccessGranted(),
                    )
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(30_000)
                mediaRepository.refreshActiveSession()
                refreshWeather(_uiState.value.settings.weatherLocation)
            }
        }
    }

    fun wakeDashboard() {
        _uiState.update { it.copy(screen = HubScreen.DASHBOARD) }
        resetInactivityTimer()
    }

    fun enterAmbient() {
        _uiState.update { it.copy(screen = HubScreen.AMBIENT) }
        inactivityJob?.cancel()
    }

    fun openSettings() {
        _uiState.update { it.copy(screen = HubScreen.SETTINGS) }
        inactivityJob?.cancel()
    }

    fun openHelp() {
        _uiState.update { it.copy(screen = HubScreen.HELP) }
        inactivityJob?.cancel()
    }

    fun closeHelp() {
        _uiState.update { it.copy(screen = HubScreen.SETTINGS) }
    }

    fun selectTab(tab: DashboardTab) {
        _uiState.update { it.copy(dashboardTab = tab) }
        resetInactivityTimer()
    }

    fun onUserInteraction() {
        if (_uiState.value.screen == HubScreen.DASHBOARD) {
            resetInactivityTimer()
        }
    }

    fun toggleNightDim() {
        setNightModeDim(!_uiState.value.settings.nightModeDimEnabled)
    }

    fun setNightModeDim(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNightModeDim(enabled)
            _uiState.update { state -> state.copy(nightDimActive = enabled) }
        }
    }

    fun setAmbientTimeout(seconds: Int) {
        viewModelScope.launch { settingsRepository.setAmbientTimeout(seconds) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setKeepScreenOn(enabled) }
    }

    fun setAmbientPhoto(uri: String?) {
        viewModelScope.launch { settingsRepository.setAmbientPhotoUri(uri) }
    }

    fun refreshWeather(location: WeatherLocation = _uiState.value.settings.weatherLocation) {
        viewModelScope.launch {
            _uiState.update { it.copy(weatherLoading = true, weatherError = null) }
            weatherRepository.fetchWeather(location)
                .onSuccess { snap ->
                    _uiState.update { it.copy(weather = snap, weatherLoading = false, weatherError = null) }
                }
                .onFailure { err ->
                    val cached = weatherRepository.cachedWeather(location)
                    if (cached != null) {
                        _uiState.update {
                            it.copy(
                                weather = cached,
                                weatherLoading = false,
                                weatherError = "Sem rede — última previsão guardada.",
                            )
                        }
                    } else {
                        _uiState.update { it.copy(weatherLoading = false, weatherError = err.message) }
                    }
                }
        }
    }

    fun loadCalendar(granted: Boolean) {
        _uiState.update { it.copy(calendarPermissionGranted = granted) }
        if (!granted) {
            _uiState.update { it.copy(calendarEvents = emptyList()) }
            return
        }
        viewModelScope.launch {
            val events = calendarRepository.upcomingEvents(limit = 20, horizonDays = 14)
            _uiState.update { it.copy(calendarEvents = events) }
        }
    }

    fun setCalendarWriteGranted(granted: Boolean) {
        _uiState.update { it.copy(calendarWriteGranted = granted) }
    }

    fun addCalendarEvent(title: String, startMillis: Long, endMillis: Long, location: String?) {
        viewModelScope.launch {
            calendarRepository
                .insertEvent(title, startMillis, endMillis, location)
                .onSuccess {
                    loadCalendar(_uiState.value.calendarPermissionGranted)
                    _uiState.update { it.copy(calendarFeedback = "Evento guardado no calendário.") }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(calendarFeedback = err.message ?: "Não foi possível guardar o evento.")
                    }
                }
        }
    }

    fun clearCalendarFeedback() {
        _uiState.update { it.copy(calendarFeedback = null) }
    }

    fun openClockTab() {
        selectTab(DashboardTab.CLOCK)
    }

    fun openMediaTab() {
        selectTab(DashboardTab.MEDIA)
    }

    fun openCalendarTab() {
        selectTab(DashboardTab.CALENDAR)
    }

    fun refreshMedia() {
        mediaRepository.refreshActiveSession()
        _uiState.update { it.copy(notificationAccessGranted = mediaRepository.isNotificationAccessGranted()) }
    }

    fun mediaPlayPause() = mediaRepository.togglePlayPause()
    fun mediaNext() = mediaRepository.skipNext()
    fun mediaPrevious() = mediaRepository.skipPrevious()

    fun searchCities(query: String) {
        _uiState.update { it.copy(citySearchQuery = query) }
        if (query.length < 2) {
            _uiState.update { it.copy(citySearchResults = emptyList()) }
            return
        }
        viewModelScope.launch {
            weatherRepository.searchCities(query)
                .onSuccess { results -> _uiState.update { it.copy(citySearchResults = results) } }
        }
    }

    fun selectCity(result: GeocodingResult) {
        viewModelScope.launch {
            val location =
                WeatherLocation(
                    name = result.name,
                    latitude = result.latitude,
                    longitude = result.longitude,
                    country = result.country,
                )
            settingsRepository.setWeatherLocation(location)
            _uiState.update { it.copy(citySearchResults = emptyList(), citySearchQuery = "") }
        }
    }

    fun setHomeBackend(backend: HomeBackend) {
        viewModelScope.launch { settingsRepository.setHomeBackend(backend) }
    }

    fun toggleHomeDeviceTypeVisible(type: DeviceType, currentlyHidden: Boolean) {
        viewModelScope.launch {
            val hidden = _uiState.value.settings.hiddenHomeDeviceTypes.toMutableSet()
            if (currentlyHidden) hidden.remove(type) else hidden.add(type)
            settingsRepository.setHiddenHomeDeviceTypes(hidden)
        }
    }

    fun setHaConfig(baseUrl: String, token: String, allowCleartext: Boolean) {
        viewModelScope.launch { settingsRepository.setHaConfig(baseUrl, token, allowCleartext) }
    }

    fun setMqttBroker(url: String) {
        viewModelScope.launch { settingsRepository.setMqttBrokerUrl(url) }
    }

    fun finishOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
            _uiState.update { it.copy(screen = HubScreen.DASHBOARD, dashboardTab = DashboardTab.HOME) }
        }
    }

    fun onboardingChooseDemo() {
        viewModelScope.launch {
            settingsRepository.setHomeBackend(HomeBackend.DEMO)
            settingsRepository.setOnboardingCompleted(true)
            _uiState.update { it.copy(screen = HubScreen.DASHBOARD, dashboardTab = DashboardTab.HOME) }
        }
    }

    fun onboardingChooseHomeAssistant() {
        viewModelScope.launch {
            settingsRepository.setHomeBackend(HomeBackend.HOME_ASSISTANT)
            _uiState.update { it.copy(screen = HubScreen.SETTINGS) }
        }
    }

    fun addReminder(title: String, dueAtMillis: Long) {
        viewModelScope.launch { reminderRepository.add(title, dueAtMillis) }
    }

    fun completeReminder(id: Long) {
        viewModelScope.launch { reminderRepository.complete(id) }
    }

    fun appendAmbientPhoto(uri: String) {
        viewModelScope.launch {
            val current = _uiState.value.settings.ambientSlideshowUris
            settingsRepository.setAmbientSlideshowUris((current + uri).distinct().take(20))
        }
    }

    fun removeAmbientPhoto(uri: String) {
        viewModelScope.launch {
            val next = _uiState.value.settings.ambientSlideshowUris.filterNot { it == uri }
            settingsRepository.setAmbientSlideshowUris(next)
            if (_uiState.value.settings.ambientPhotoUri == uri) {
                settingsRepository.setAmbientPhotoUri(next.firstOrNull())
            }
        }
    }

    fun clearAmbientPhotos() {
        viewModelScope.launch {
            settingsRepository.setAmbientSlideshowUris(emptyList())
            settingsRepository.setAmbientPhotoUri(null)
        }
    }

    fun setAmbientWallpaper(id: String) {
        viewModelScope.launch { settingsRepository.setAmbientWallpaperId(id) }
    }

    fun setAmbientSlideSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setAmbientSlideSeconds(seconds) }
    }

    fun startTimer(millis: Long, label: String) {
        alarmsRepository.startTimer(millis, label)
        resetInactivityTimer()
    }

    fun pauseTimer(id: String) = alarmsRepository.pauseTimer(id)
    fun resumeTimer(id: String) = alarmsRepository.resumeTimer(id)
    fun cancelTimer(id: String) = alarmsRepository.cancelTimer(id)

    fun addAlarm(label: String, hour: Int, minute: Int) {
        viewModelScope.launch { alarmsRepository.addAlarm(label, hour, minute, daysBitmask = 0) }
    }

    fun toggleAlarm(id: Long, enabled: Boolean) {
        viewModelScope.launch { alarmsRepository.toggleAlarm(id, enabled) }
    }

    fun deleteAlarm(id: Long) {
        viewModelScope.launch { alarmsRepository.deleteAlarm(id) }
    }

    private fun resetInactivityTimer() {
        inactivityJob?.cancel()
        val timeout = _uiState.value.settings.ambientTimeoutSeconds * 1000L
        inactivityJob =
            viewModelScope.launch {
                delay(timeout)
                if (_uiState.value.screen == HubScreen.DASHBOARD) {
                    enterAmbient()
                }
            }
    }
}