package com.wmapplet.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@JdbcTest
@ActiveProfiles("jdbc-test")
class JdbcOrderRepositoryTest {
    @Autowired JdbcTemplate jdbc;

    @Test
    void persistsAndReadsOrder() {
        UUID merchant = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID order = UUID.randomUUID();
        jdbc.update("INSERT INTO merchants(id,name,business_status,delivery_fee_fen,commission_rate_bps) VALUES(?,?,?,?,?)", merchant.toString(), "测试店", "OPEN", 500, 500);
        var repository = new JdbcOrderRepository(jdbc);

        repository.save(new OrderRepository.PersistedOrder(order, merchant, 2800, 500, "PENDING_PAYMENT"));

        assertThat(repository.find(order)).isPresent();
    }
}
