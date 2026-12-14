package com.dangtiendat.eshop.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Configuration @Profile("ai")
public class AiConfiguration {
    @Bean ChatClient shoppingChatClient(ChatModel model) { return ChatClient.builder(model).build(); }

    @Bean
    VectorStore productVectorStore(EmbeddingModel embeddings,
                                  @Value("${app.vector.url}") String url,
                                  @Value("${app.vector.username}") String username,
                                  @Value("${app.vector.password}") String password,
                                  @Value("${app.vector.dimensions}") int dimensions) {
        // Intentionally not a DataSource bean: JPA/Flyway keep the business database.
        var vectorDataSource = new DriverManagerDataSource(url, username, password);
        vectorDataSource.setDriverClassName("org.postgresql.Driver");
        return PgVectorStore.builder(new JdbcTemplate(vectorDataSource), embeddings)
                .dimensions(dimensions).vectorTableName("eshop_product_vectors")
                .initializeSchema(true).build();
    }
}
