package dev.kevin.kevawale.presentation.ending

import androidx.lifecycle.ViewModel
import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.usecase.MarkEndingSeenUseCase
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.presentation.campaign.CampaignViewModel
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EndingUiState(
    val stars: Int,
    val maxStars: Int,
)

sealed interface EndingEvent {
    data object DoneClicked : EndingEvent
}

/** Fin de la Route des Maîtres : enregistre qu'elle a été vue, puis ramène au village (titre). */
class EndingViewModel(
    observeProgress: ObserveProgressUseCase,
    markEndingSeen: MarkEndingSeenUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _state =
        MutableStateFlow(EndingUiState(Campaign.totalStars(observeProgress().value), Masters.ALL.size * CampaignViewModel.STARS_PER_MASTER))
    val state: StateFlow<EndingUiState> = _state.asStateFlow()

    init {
        markEndingSeen()
    }

    fun onEvent(event: EndingEvent) {
        when (event) {
            EndingEvent.DoneClicked -> navigator.home()
        }
    }
}
