package com.apc.smartinstallation.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface MeterApiService {
//    @FormUrlEncoded
//    @POST("api/save_meter_reading.php") // Replace with your actual endpoint
//    suspend fun saveMeterReading(
//        @Field("meter_number") meterNumber: String,
//        @Field("meter_make") meterMake: String,
//        @Field("reading_value") readingValue: String,
//        @Field("image_path") imagePath: String,
//        @Field("latitude") latitude: String,
//        @Field("longitude") longitude: String,
//        @Field("meter_type") meterType: String = "old",
//        @Field("condition") condition: String? = null,
//        @Field("phase") phase: Int? = null,
//        @Field("manualReading") manualReading: String
//    ): Response<ApiResponse>

    @POST("save_meter_reading.php")
    suspend fun saveMeterReading(
        @Body request: MeterReadingRequest
    ): Response<ApiResponse>



    // Add more API endpoints as needed
}