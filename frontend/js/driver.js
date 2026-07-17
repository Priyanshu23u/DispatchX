// 🔧 Change this to your Render backend URL when deploying
const BACKEND_URL = "http://localhost:8080";

function startDriving() {
    const orderId = document.getElementById("orderId").value.trim();

    if (!orderId) {
        alert("Please enter an Order ID");
        return;
    }

    // Update UI elements
    document.getElementById("status-card").style.display = "block";
    document.getElementById("status").innerText = "Active: Broadcasting Location...";
    showToast(`Transmitter activated for Order #${orderId}`, 'success');

    let lastSentTime = 0;

    navigator.geolocation.watchPosition(position => {
        const now = Date.now();

        // Broadcast every 2 seconds
        if (now - lastSentTime < 2000) return;
        lastSentTime = now;

        const lat = position.coords.latitude;
        const lng = position.coords.longitude;

        // Display current transmission values
        document.getElementById("coordinates").innerText = `${lat.toFixed(6)}, ${lng.toFixed(6)}`;

        const payload = {
            orderId: orderId,
            lat: lat,
            lng: lng,
            driverState: "DELIVERING" // Set current state to DELIVERING
        };

        console.log("Transmitting payload:", payload);

        fetch(`${BACKEND_URL}/tracking/update`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        }).then(res => {
            if (res.ok) {
                console.log("Transmission successful");
            } else {
                console.error("Transmission failed:", res.statusText);
            }
        }).catch(err => {
            console.error("Network error during transmission:", err);
        });

    }, error => {
        console.error("Geolocation error:", error);
        document.getElementById("status").innerText = "Error: Geolocation blocked or unavailable";
        document.getElementById("status").style.color = "#ef4444";
        showToast("Error acquiring GPS lock.", 'info');
    }, {
        enableHighAccuracy: true
    });
}