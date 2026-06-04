// 🔧 Change this to your Render backend URL when deploying
const BACKEND_URL = "http://localhost:8080";

function startDriving() {

    const orderId = document.getElementById("orderId").value; // ✅ FIX

    if (!orderId) {
        alert("Enter Order ID");
        return;
    }

    document.getElementById("status").innerText = "Tracking started...";

    let lastSentTime = 0;

    navigator.geolocation.watchPosition(position => {

        const now = Date.now();

        // send every 2 sec
        if (now - lastSentTime < 2000) return;
        lastSentTime = now;

        const payload = {
            orderId: orderId, // ✅ now correct
            lat: position.coords.latitude,
            lng: position.coords.longitude
        };

        console.log("Sending:", payload);

        fetch(`${BACKEND_URL}/tracking/update`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        });

    }, error => {
        console.error(error);
    }, {
        enableHighAccuracy: true
    });
}