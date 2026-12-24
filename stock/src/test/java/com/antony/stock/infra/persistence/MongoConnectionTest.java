package com.antony.stock.infra.persistence;

import org.bson.Document;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class MongoConnectionTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    @DisplayName("Deve conectar ao MongoDB stock_db e responder ao ping")
    void shouldConnectToStockMongoDatabase() {
        Document result = mongoTemplate.executeCommand(new Document("ping", 1));

        assertNotNull(result);
        assertEquals(1.0, result.getDouble("ok"));
        assertEquals("stock_db", mongoTemplate.getDb().getName());
    }
}
