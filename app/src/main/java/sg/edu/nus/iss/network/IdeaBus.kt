package sg.edu.nus.iss.network

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// In-process event bus: participant -> facilitator idea updates (same-device scenario).
// FacilitatorIdeaViewModel subscribes; IdeaViewModel emits on successful submission.
object IdeaBus {
    private val _ideaSubmitted = MutableSharedFlow<Long>(extraBufferCapacity = 8)
    val ideaSubmitted: SharedFlow<Long> = _ideaSubmitted.asSharedFlow()

    fun notifyIdeaSubmitted(sessionId: Long) {
        _ideaSubmitted.tryEmit(sessionId)
    }
}
