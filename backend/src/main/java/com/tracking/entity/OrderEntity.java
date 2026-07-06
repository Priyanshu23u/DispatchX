@Entity
@Table(name="orders")
public class OrderEntity {

    @Id
    private String orderId;

    private String driverId;

    private double pickupLat;
    private double pickupLng;

    private double deliveryLat;
    private double deliveryLng;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private LocalDateTime assignedAt;

    private LocalDateTime deliveredAt;

}