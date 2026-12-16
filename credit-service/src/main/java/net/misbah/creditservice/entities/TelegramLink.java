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

/** Association entre un compte Telegram (chatId) et une identite Keycloak. */
@Entity
@Table(name = "telegram_links")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLink {
    @Id
    private Long chatId;
    @Column(nullable = false, unique = true)
    private String customerId;
    private String customerName;
    private Instant linkedAt;
}
