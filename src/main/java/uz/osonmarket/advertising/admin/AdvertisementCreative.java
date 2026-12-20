package uz.osonmarket.advertising.admin;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "advertisement_creatives")
@IdClass(AdvertisementCreativeId.class)
class AdvertisementCreative {

    enum LocaleSlot {
        UNIVERSAL,
        UZ,
        RU
    }

    enum Format {
        IMAGE,
        VIDEO,
        HTML
    }

    @Id
    @Column(name = "advertisement_id", nullable = false)
    UUID advertisementId;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    LocaleSlot locale;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    Format format;

    @Column(name = "media_id")
    UUID mediaId;

    @Column(name = "html_content", columnDefinition = "text")
    String htmlContent;

    @Column(nullable = false)
    Instant createdAt = Instant.now();

    @Column(nullable = false)
    Instant updatedAt = Instant.now();
}