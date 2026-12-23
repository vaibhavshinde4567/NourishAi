package com.example.data.fit

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface GoogleFitApiService {

    @POST("fitness/v1/users/me/dataset:aggregate")
    suspend fun aggregate(
        @Header("Authorization") bearerToken: String,
        @Body request: AggregateRequest
    ): Response<AggregateResponse>
}
