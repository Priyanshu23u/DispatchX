// 🔧 Change this to your Render backend URL when deploying
const BACKEND_URL = "http://localhost:8080";
const WS_URL = BACKEND_URL.replace(/^http/, "ws");

let socket;

function startTracking() {
    const orderId = document.getElementById("orderId").value;

    if (!orderId) {
        alert("Enter Order ID");
        return;
    }

    socket = new WebSocket(`${WS_URL}/ws/location/${orderId}`);

    // 🔥 Receive updates (for customer)
    socket.onmessage = function(event) {
        const data = JSON.parse(event.data);
        updateMarker(data.lat, data.lng);
    };

    // 🔥 SEND REAL LOCATION (driver simulation)
    navigator.geolocation.watchPosition(position => {

        const payload = {
            orderId: orderId,
            lat: position.coords.latitude,
            lng: position.coords.longitude
        };

        // send to backend API
        fetch(`${BACKEND_URL}/tracking/update`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        });

    }, error => {
        console.error("Location error:", error);
    }, {
        enableHighAccuracy: true
    });
}