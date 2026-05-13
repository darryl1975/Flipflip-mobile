package sg.edu.nus.iss.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

// Auth
data class PinRequestBody(val email: String)
data class PinRequestResponse(val message: String)
data class PinVerifyBody(val email: String, val pin: String)
data class PinVerifyResponse(val verified: Boolean, val message: String)

// Users
data class UserDto(
    val id: Long,
    val name: String,
    val email: String,
    val createdAt: String,
    val updatedAt: String
)

// Brainstorming sessions
data class BrainstormingSessionDto(
    val id: Long,
    val title: String,
    val joinCode: String,
    val startDate: String,
    val endDate: String,
    val facilitatorId: Long,
    val facilitatorName: String,
    val facilitatorEmail: String,
    val createdAt: String,
    val updatedAt: String
)

data class CreateSessionBody(
    val title: String,
    val startDate: String,
    val endDate: String,
    val facilitatorId: Long
)

// Session participants
data class SessionParticipantDto(
    val id: Long,
    val sessionId: Long,
    val sessionTitle: String,
    val joinCode: String,
    val sessionStartDate: String,
    val sessionEndDate: String,
    val participantId: Long,
    val participantName: String,
    val participantEmail: String,
    val joinedAt: String
)

data class JoinSessionBody(
    val joinCode: String,
    val userId: Long
)

// Ideas
data class SubmitIdeaBody(
    val content: String,
    val contributorId: Long
)

data class IdeaDto(
    val id: Long,
    val content: String,
    val sessionId: Long,
    val sessionTitle: String,
    val contributorId: Long,
    val contributorName: String,
    val createdAt: String
)

interface FlipflipApiService {

    // Auth
    @POST("api/v1/auth/pin/request")
    suspend fun requestPin(@Body body: PinRequestBody): Response<PinRequestResponse>

    @POST("api/v1/auth/pin/verify")
    suspend fun verifyPin(@Body body: PinVerifyBody): Response<PinVerifyResponse>

    // Users
    @GET("api/v1/users/email/{email}")
    suspend fun getUserByEmail(@Path("email") email: String): Response<UserDto>

    // Brainstorming — facilitator
    @GET("api/v1/brainstorming/facilitator/{facilitatorId}")
    suspend fun getSessionsByFacilitator(
        @Path("facilitatorId") facilitatorId: Long
    ): Response<List<BrainstormingSessionDto>>

    @POST("api/v1/brainstorming")
    suspend fun createSession(@Body body: CreateSessionBody): Response<BrainstormingSessionDto>

    // Sessions — participant
    @GET("api/v1/sessions/user/{userId}")
    suspend fun getSessionsJoinedByUser(
        @Path("userId") userId: Long
    ): Response<List<SessionParticipantDto>>

    @POST("api/v1/sessions/join")
    suspend fun joinSession(@Body body: JoinSessionBody): Response<SessionParticipantDto>

    // Ideas
    @POST("api/v1/sessions/{sessionId}/ideas")
    suspend fun submitIdea(
        @Path("sessionId") sessionId: Long,
        @Body body: SubmitIdeaBody
    ): Response<IdeaDto>

    @GET("api/v1/sessions/{sessionId}/ideas")
    suspend fun getIdeasForSession(
        @Path("sessionId") sessionId: Long
    ): Response<List<IdeaDto>>
}
