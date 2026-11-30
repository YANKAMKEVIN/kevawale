package dev.kevin.kevawale.presentation.campaign

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevawale.domain.campaign.Campaign
import dev.kevin.kevawale.domain.campaign.Masters
import dev.kevin.kevawale.domain.model.MasterRecord
import dev.kevin.kevawale.domain.model.Progress
import dev.kevin.kevawale.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevawale.presentation.navigation.AppNavigator
import dev.kevin.kevawale.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class CampaignViewModel(
    observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    val state: StateFlow<CampaignUiState> =
        observeProgress()
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value))

    fun onEvent(event: CampaignEvent) {
        when (event) {
            is CampaignEvent.MasterClicked ->
                if (state.value.masters.any { it.id == event.id && it.isUnlocked }) navigator.open(Route.MasterIntro(event.id))
            CampaignEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(p: Progress): CampaignUiState {
        val beaten = Campaign.beaten(p)
        return CampaignUiState(
            masters =
                Masters.ALL.map { m ->
                    MasterCardUiState(
                        id = m.id,
                        index = m.index,
                        name = m.name,
                        title = m.title,
                        place = m.place,
                        portrait = m.portrait,
                        accent = m.accent,
                        isUnlocked = Campaign.isUnlocked(m.index, beaten),
                        stars = (p.campaign[m.id] ?: MasterRecord()).stars,
                    )
                },
            totalStars = Campaign.totalStars(p),
            maxStars = Masters.ALL.size * STARS_PER_MASTER,
        )
    }

    companion object {
        const val STARS_PER_MASTER = 3
    }
}
