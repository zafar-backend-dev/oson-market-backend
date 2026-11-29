package uz.osonmarket.catalog.social;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "personal_user_blocks")
class PersonalUserBlock {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(nullable = false)
    UUID blockerId;
    @Column(nullable = false)
    UUID blockedId;
}
