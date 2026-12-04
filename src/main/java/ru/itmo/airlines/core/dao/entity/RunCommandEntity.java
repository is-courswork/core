package ru.itmo.airlines.core.dao.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.itmo.airlines.core.api.model.FlightPurchaseRequest;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "run_command")
@Getter
@Setter
public class RunCommandEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id", nullable = false)
    private RunEntity run;

    @Column(name = "idempotency_key", nullable = false, columnDefinition = "text")
    private String idempotencyKey;

    @Column(name = "command_type", nullable = false, length = 32)
    private String commandType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(columnDefinition = "text")
    private String reason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "purchase_request", columnDefinition = "jsonb")
    private FlightPurchaseRequest purchaseRequest;

    @Column(name = "ticket_id")
    private UUID ticketId;
}
