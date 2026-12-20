package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "electronic_payment_settings")
class ElectronicPaymentSettings {
    static final short SINGLETON_ID = 1;

    @Id
    short id;

    @Enumerated(EnumType.STRING)
    @Column(name = "active_system", nullable = false, length = 20)
    ElectronicPaymentSystem activeSystem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hamyon_card_id")
    PaymentBankCard hamyonCard;

    @Column(name = "hamyon_shop_id", length = 100)
    String hamyonShopId;

    @JsonIgnore
    @Column(name = "hamyon_shop_key_encrypted", columnDefinition = "bytea")
    byte[] hamyonShopKeyEncrypted;

    protected ElectronicPaymentSettings() {}
}
