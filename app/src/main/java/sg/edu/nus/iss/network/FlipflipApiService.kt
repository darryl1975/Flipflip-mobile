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

// Brainstorming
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

interface FlipflipApiService {

    // Auth
    @POST("api/v1/auth/pin/request")
    suspend fun requestPin(@Body body: PinRequestBody): Response<PinRequestResponse>

    @POST("api/v1/auth/pin/verify")
    suspend fun verifyPin(@Body body: PinVerifyBody): Response<PinVerifyResponse>

    // Users
    @GET("api/v1/users/email/{email}")
    suspend fun getUserByEmail(@Path("email") email: String): Response<UserDto>

    // Brainstorming
    @GET("api/v1/brainstorming/facilitator/{facilitatorId}")
    suspend fun getSessionsByFacilitator(
        @Path("facilitatorId") facilitatorId: Long
    ): Response<List<BrainstormingSessionDto>>

    @POST("api/v1/brainstorming")
    suspend fun createSession(@Body body: CreateSessionBody): Response<BrainstormingSessionDto>
}
