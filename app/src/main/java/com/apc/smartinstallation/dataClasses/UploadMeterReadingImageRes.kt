package com.apc.smartinstallation.dataClasses

data class UploadMeterReadingImageRes(
    val address: String,
    val agency: String,
    val ca_no: String,
    var meter_model: String,
    val consumer: String,
    val created_at: String,
    var exception: String,
    var id: Int,
    var image_path: String,
    val lat_long: String,
    val location: String,
    val location_type: String,
    var meter_no: String,
    val meter_reader: String,
    var meter_reading: String,
    val mru: String,
    val reading_date_time: String,
    var ocr_unit: String?,
    val site_location: String,
    val unit: String,
    val updated_at: String,
    var new_meter_no: String? = null,
    var new_meter_reading: String? = null,
    var mrn_text: String? =null
)