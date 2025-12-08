//Source: feature/running/src/main/java/com/bpmrun/feature/running/presentation/RunningViewModel.kt

@HiltViewModel
class RunningViewModel @Inject constructor(
    private val application: Application,
    private val startRunUseCase: StartRunUseCase,
    private val stopRunUseCase: StopRunUseCase,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine,
    //...
) : ViewModel() {    
    private val _state = MutableStateFlow(RunningScreenState())
    val state: StateFlow<RunningScreenState> = _state.asStateFlow()
    
    private var targetTempo: Float = 1.0f
    private var currentSmoothedTempo: Float = 1.0f
    //...

    private fun startTempoSmoother() {
        viewModelScope.launch {
            while (true) {
                delay(200) //Update 5 times a second
                
                //Determine if we should apply tempo adjustment
                val shouldApplyTempo = (_state.value.tempoMode == TempoMode.AUTO && _state.value.isTempoMatchEnabled) ||
                                       _state.value.tempoMode == TempoMode.MANUAL
                
                if (shouldApplyTempo) {
                    //Linear interpolation: 15% target + 85% current (becomes exponential due to repeated application)
                    val alpha = 0.15f
                    val diff = targetTempo - currentSmoothedTempo
                    
                    //Only change if tempodelta is above 1% of current
                    if (kotlin.math.abs(diff) > 0.01f) {
                        currentSmoothedTempo += diff * alpha
                        audioEngine.setTempo(currentSmoothedTempo)
                        _state.update { it.copy(currentTempo = currentSmoothedTempo) }
                    }
                }
            }
        }
    }

    //Update target tempo based on real-time cadence
    private fun observeCadence() {
        viewModelScope.launch {
            cadenceDetector.getCadenceFlow().collect { cadenceData ->
                //...
                
                //Avoid changing tempo for low cadences
                if (cadenceData.cadence >= minCadenceForTempoSync) {
                    updateTargetTempo(cadenceData.cadence)
                }
            }
        }
    }

    //Calculate tempo multiplier from cadence
    private fun updateTargetTempo(cadence: Int) {
        val trackBpm = _state.value.trackBpm ?: return
        
        //Calculate raw tempo multiplier
        val rawTempo = cadence.toFloat() / trackBpm
        
        //Avoid extreme tempo changes
        targetTempo = rawTempo.coerceIn(minTempo, maxTempo)
    }
}
