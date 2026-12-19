package com.github.triplet.gradle.androidpublisher.internal

import com.google.api.client.http.LowLevelHttpRequest
import com.google.api.client.http.LowLevelHttpResponse
import com.google.api.client.json.Json
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.testing.http.MockHttpTransport
import com.google.api.client.testing.http.MockLowLevelHttpRequest
import com.google.api.client.testing.http.MockLowLevelHttpResponse
import com.google.api.services.androidpublisher.AndroidPublisher
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class DefaultPlayPublisherTest {
    @Test
    fun `One-time products response without a body returns no products`() {
        val publisher = publisherOf { MockLowLevelHttpResponse().setStatusCode(204) }

        assertThat(publisher.getInAppProducts()).isEmpty()
    }

    @Test
    fun `Subscriptions response without a body returns no subscriptions`() {
        val publisher = publisherOf { MockLowLevelHttpResponse().setStatusCode(204) }

        assertThat(publisher.getInAppSubscriptions()).isEmpty()
    }

    @Test
    fun `One-time products are read across pages`() {
        val publisher = publisherOf { url ->
            json(
                    if ("pageToken=next" in url) {
                        """{"oneTimeProducts": [{"productId": "b"}]}"""
                    } else {
                        """{"oneTimeProducts": [{"productId": "a"}], "nextPageToken": "next"}"""
                    }
            )
        }

        assertThat(publisher.getInAppProducts().map { it.productId }).containsExactly("a", "b").inOrder()
    }

    private fun json(content: String) = MockLowLevelHttpResponse()
            .setContentType(Json.MEDIA_TYPE)
            .setContent(content)

    private fun publisherOf(respond: (url: String) -> LowLevelHttpResponse): DefaultPlayPublisher {
        val transport = object : MockHttpTransport() {
            override fun buildRequest(method: String, url: String): LowLevelHttpRequest =
                    object : MockLowLevelHttpRequest(url) {
                        override fun execute() = respond(url)
                    }
        }
        val androidPublisher = AndroidPublisher.Builder(transport, GsonFactory.getDefaultInstance(), null)
                .setApplicationName("test")
                .build()
        return DefaultPlayPublisher(androidPublisher, "com.example.app")
    }
}
