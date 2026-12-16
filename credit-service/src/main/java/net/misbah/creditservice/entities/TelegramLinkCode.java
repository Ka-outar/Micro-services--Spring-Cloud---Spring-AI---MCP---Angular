package net.misbah.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Code a usage unique genere depuis une session Angular authentifiee. */
@Entity
@Table(name = "telegram_link_codes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLinkCode {
    @Id
    private String code;
    @Column(nullable = false)
    private String customerId;
    private String customerName;
    @Column(nullable = false)
    private Instant expiresAt;
}
