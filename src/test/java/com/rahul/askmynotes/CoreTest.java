package com.rahul.askmynotes;

import org.junit.jupiter.api.Test;

class CoreTest {
    @Test void validatesUploads() { CoreChecks.uploads(); }
    @Test void limitsMatchesAndReturnsDistinctSources() { CoreChecks.retrieval(); }
    @Test void avoidsGenerationWithoutEvidence() { CoreChecks.missingEvidence(); }
    @Test void directChatSkipsRetrieval() { CoreChecks.chat(); }
}
