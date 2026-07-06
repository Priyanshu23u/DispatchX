@Entity
public class DeliveryHistory {

    private String orderId;

    private String driverId;

    private double totalDistance;

    private long totalTime;

    private double averageSpeed;

    private LocalDateTime startedAt;

    private LocalDateTime deliveredAt;

}