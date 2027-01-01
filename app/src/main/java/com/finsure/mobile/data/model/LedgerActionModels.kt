package com.finsure.mobile.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BulkEditRequest(
    val ids: List<String>,
    @SerialName("user_category") val userCategory: String? = null,
    val notes: String? = null,
    val merchant: String? = null,
    @SerialName("tag_ids") val tagIds: List<String>? = null,
)

@Serializable
data class BulkDeleteRequest(val ids: List<String>)

@Serializable
data class BulkCountDto(val updated: Int = 0, val deleted: Int = 0)

@Serializable
data class LinkTransferRequest(
    @SerialName("txn_id") val txnId: String,
    @SerialName("counter_txn_id") val counterTxnId: String,
)

@Serializable
data class UnlinkTransferRequest(@SerialName("txn_id") val txnId: String)

@Serializable
data class SplitItemDto(
    val id: String = "",
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    val category: String = "",
    val subcategory: String? = null,
    val notes: String? = null,
)

@Serializable
data class SplitWrite(
    val amount: String,
    val category: String,
    val subcategory: String? = null,
    val notes: String? = null,
)

@Serializable
data class ReplaceSplitsRequest(val splits: List<SplitWrite>)

@Serializable
data class TagIdsRequest(@SerialName("tag_ids") val tagIds: List<String>)
