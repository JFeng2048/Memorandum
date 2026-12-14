package com.jfeng2048.memorandum.domain

import com.jfeng2048.memorandum.domain.repository.AnswerEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnswerEndpointTest {
    @Test fun acceptsHostBaseAndFullEndpoint() {
        assertEquals(AnswerEndpoint.OFFICIAL, AnswerEndpoint.normalize(" 60s.viki.moe/ "))
        assertEquals(AnswerEndpoint.OFFICIAL, AnswerEndpoint.normalize("https://60s.viki.moe/v2/answer/"))
        assertEquals("https://example.org:8443/api", AnswerEndpoint.normalize("example.org:8443/api/"))
    }

    @Test fun refusesCredentialsCleartextAndQueryParameters() {
        listOf("", "https://", "a b", "http://example.org", "https://user:pass@example.org",
            "example.org?name=alice", "example.org#test", "example.org:99999", "example.org/x/../y").forEach {
            assertNull(it, AnswerEndpoint.normalize(it))
        }
    }
}
