// 🔧 Change this to your Render backend URL when deploying
const BACKEND_URL = "http://localhost:8080";
const WS_URL = BACKEND_URL.replace(/^http/, "ws");

let socket;

async function startTracking() {
    const orderId = document.getElementById("orderId").value.trim();

    if (!orderId) {
        alert("Please enter a valid Order ID");
        return;
    }

    showToast(`Searching for Order #${orderId}...`, 'info');

    try {
        // Fetch order details from the backend
        const response = await fetch(`${BACKEND_URL}/order/${orderId}`);
        if (!response.ok) {
            throw new Error("Order not found");
        }
        
        const order = await response.json();
        if (!order) {
            showToast("Order ID not found on database.", 'info');
            alert("Order not found.");
            return;
        }

        // Show dashboard modules
        document.getElementById("stepper-card").style.display = "block";
        document.getElementById("dashboard").style.display = "grid";

        // Fill initial details
        document.getElementById("display-order-id").innerText = order.orderId;
        document.getElementById("display-order-status").innerText = order.status;
        document.getElementById("driver-name").innerText = order.driverId.toUpperCase();
        document.getElementById("driver-initials").innerText = order.driverId.charAt(0).toUpperCase();

        // Initialize Stepper state
        updateStepper(order.status);
        showToast("Order loaded! Connecting live channel...", 'success');

        // Setup the map using coordinates from the order
        const pickup = { lat: order.pickupLat, lng: order.pickupLng };
        const delivery = { lat: order.deliveryLat, lng: order.deliveryLng };
        
        initTrackingMap(pickup, delivery, order.driverId);

        // Close existing socket if open
        if (socket) {
            socket.close();
        }

        // Connect Websocket
        socket = new WebSocket(`${WS_URL}/ws/location/${orderId}`);

        socket.onmessage = function(event) {
            const data = JSON.parse(event.data);
            if (data.driverId !== order.driverId) return;

            // Update details status
            if (data.driverState) {
                document.getElementById("display-order-status").innerText = data.driverState;
            }

            // Update marker position and stats dashboard
            updateTrackingUI(data.lat, data.lng, data.driverState, order.deliveryLat, order.deliveryLng);
            
            if (data.driverState === 'DELIVERED') {
                socket.close();
            }
        };

        socket.onclose = () => {
            console.log("Tracking WebSocket closed.");
        };

    } catch (error) {
        console.error("Tracking Error:", error);
        alert("Error: Could not retrieve tracking details. Make sure the backend is running and the Order ID is valid.");
    }
}