package com.rahul.askmynotes;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AIConfig {
    @Bean
    VectorStore vectorStore(EmbeddingModel embeddings) {
        return SimpleVectorStore.builder(embeddings).build();
    }

    @Bean
    ChatService chatService(ChatClient.Builder builder, DocumentService documents) {
        ChatClient client = builder.build();
        return new ChatService(documents::search, (system, input) ->
                client.prompt().system(system).user(input).call().content());
    }
}
