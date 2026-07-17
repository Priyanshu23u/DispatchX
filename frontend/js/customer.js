const BACKEND_URL = "http://localhost:8080";
const WS_URL = BACKEND_URL.replace(/^http/, "ws");

let map, driverMarker, restaurantMarker, customerMarker, routeLine;
let lastPos = null;
let lastTime = null;
let hasReceivedLocation = false;
let isConfettiTriggered = false;

// 🎨 Custom Leaflet Icons
const motorcycleIcon = L.icon({
    iconUrl: 'https://cdn-icons-png.flaticon.com/512/1715/1715261.png',
    iconSize: [44, 44],
    iconAnchor: [22, 22],
    popupAnchor: [0, -20]
});

const homeIcon = L.icon({
    iconUrl: 'https://cdn-icons-png.flaticon.com/512/619/619034.png',
    iconSize: [38, 38],
    iconAnchor: [19, 38],
    popupAnchor: [0, -32]
});

const shopIcon = L.icon({
    iconUrl: 'https://cdn-icons-png.flaticon.com/512/5687/5687708.png',
    iconSize: [38, 38],
    iconAnchor: [19, 38],
    popupAnchor: [0, -32]
});

// 📏 Haversine formula to compute distance in km
function haversine(a, b) {
    const R = 6371;
    const dLat = (b.lat - a.lat) * Math.PI / 180;
    const dLng = (b.lng - a.lng) * Math.PI / 180;
    const s =
        Math.sin(dLat / 2) ** 2 +
        Math.cos(a.lat * Math.PI / 180) *
        Math.cos(b.lat * Math.PI / 180) *
        Math.sin(dLng / 2) ** 2;
    return 2 * R * Math.atan2(Math.sqrt(s), Math.sqrt(1 - s));
}

// 🎬 Smooth transition animation for marker
function smoothMove(marker, from, to, ms = 900) {
    const steps = 30;
    let i = 0;
    const dLat = (to.lat - from.lat) / steps;
    const dLng = (to.lng - from.lng) / steps;

    const timer = setInterval(() => {
        i++;
        const lat = from.lat + dLat * i;
        const lng = from.lng + dLng * i;
        marker.setLatLng([lat, lng]);
        if (i >= steps) clearInterval(timer);
    }, ms / steps);
}

// 💬 Toast Notifications
function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    toast.className = `toast-custom ${type === 'success' ? 'success' : ''}`;
    toast.innerHTML = `<span>🔔</span> <div style="font-weight: 500;">${message}</div>`;
    container.appendChild(toast);
    setTimeout(() => toast.classList.add('show'), 100);
    setTimeout(() => {
        toast.classList.remove('show');
        setTimeout(() => toast.remove(), 400);
    }, 4500);
}

// 📈 Update the Stepper UI
function updateStepper(state) {
    const steps = ['placed', 'preparing', 'delivering', 'delivered'];
    let activeIndex = 0;

    if (state === 'PLACED') {
        activeIndex = 0;
    } else if (state === 'PREPARING' || state === 'ASSIGNED') {
        activeIndex = 1;
    } else if (state === 'DELIVERING' || state === 'PICKED_UP') {
        activeIndex = 2;
    } else if (state === 'DELIVERED') {
        activeIndex = 3;
    }

    const progressLine = document.getElementById('step-progress');
    if (progressLine) {
        progressLine.style.width = `${(activeIndex / 3) * 100}%`;
    }

    steps.forEach((step, idx) => {
        const el = document.getElementById(`step-${step}`);
        if (!el) return;
        if (idx < activeIndex) {
            el.className = 'step completed';
        } else if (idx === activeIndex) {
            el.className = 'step active';
        } else {
            el.className = 'step';
        }
    });
}

// 🎉 Trigger Confetti Particle Explosion
function triggerConfetti() {
    if (isConfettiTriggered) return;
    isConfettiTriggered = true;
    
    const duration = 5 * 1000;
    const end = Date.now() + duration;

    (function frame() {
        confetti({
            particleCount: 4,
            angle: 60,
            spread: 55,
            origin: { x: 0, y: 0.8 },
            colors: ['#38bdf8', '#34d399', '#fb923c']
        });
        confetti({
            particleCount: 4,
            angle: 120,
            spread: 55,
            origin: { x: 1, y: 0.8 },
            colors: ['#38bdf8', '#34d399', '#fb923c']
        });

        if (Date.now() < end) {
            requestAnimationFrame(frame);
        }
    }());
}

// 📦 Main Track Order Function
async function trackOrder() {
    document.getElementById("track-btn").disabled = true;
    document.getElementById("track-btn").innerText = "⌛ Locating & Creating Order...";

    navigator.geolocation.getCurrentPosition(async (pos) => {
        const customerLoc = { lat: pos.coords.latitude, lng: pos.coords.longitude };
        const restaurantLoc = { lat: customerLoc.lat + 0.008, lng: customerLoc.lng + 0.008 };

        // Generate Order ID
        const orderId = "ORD" + Date.now().toString().slice(-6);

        showToast(`Creating Order #${orderId}...`, 'info');

        try {
            const response = await fetch(
                `${BACKEND_URL}/order/create?orderId=${orderId}&pickupLat=${restaurantLoc.lat}&pickupLng=${restaurantLoc.lng}&deliveryLat=${customerLoc.lat}&deliveryLng=${customerLoc.lng}`,
                { method: "POST" }
            );
            
            if (!response.ok) {
                throw new Error("Unable to create order");
            }
            
            const order = await response.json();
            
            if (!order || !order.driverId) {
                alert("No delivery driver available at the moment.");
                resetTrackingButton();
                return;
            }

            // Reveal dashboard panels
            document.getElementById("stepper-card").style.display = "block";
            document.getElementById("dashboard").style.display = "grid";
            
            // Set order metadata
            document.getElementById("display-order-id").innerText = order.orderId;
            document.getElementById("driver-name").innerText = order.driverId.toUpperCase();
            document.getElementById("driver-initials").innerText = order.driverId.charAt(0).toUpperCase();

            // Set stepper to Preparing
            updateStepper('PREPARING');
            showToast(`Driver ${order.driverId} assigned to your order!`, 'info');

            // Initialize Map
            map = L.map("map").setView([restaurantLoc.lat, restaurantLoc.lng], 14);
            
            L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
                attribution: "© OpenStreetMap contributors"
            }).addTo(map);

            // Add restaurant & customer markers
            restaurantMarker = L.marker([restaurantLoc.lat, restaurantLoc.lng], { icon: shopIcon })
                .addTo(map)
                .bindPopup("<b>Restaurant</b><br>Preparing your order")
                .openPopup();
                
            customerMarker = L.marker([customerLoc.lat, customerLoc.lng], { icon: homeIcon })
                .addTo(map)
                .bindPopup("<b>You</b><br>Delivery Destination");

            // Driver starts at restaurant
            driverMarker = L.marker([restaurantLoc.lat, restaurantLoc.lng], { icon: motorcycleIcon })
                .addTo(map)
                .bindPopup(`<b>Driver (${order.driverId})</b>`);

            routeLine = L.polyline([], { color: '#38bdf8', weight: 5, opacity: 0.8 }).addTo(map);

            // Adjust view to fit all markers
            const bounds = L.latLngBounds([restaurantLoc, customerLoc]);
            map.fitBounds(bounds, { padding: [50, 50] });

            // Connect Websocket
            const socket = new WebSocket(`${WS_URL}/ws/location/${orderId}`);

            socket.onmessage = (e) => {
                const now = Date.now() / 1000;
                const d = JSON.parse(e.data);
                if (d.driverId !== order.driverId) return;

                const cur = { lat: d.lat, lng: d.lng };

                // Handle first location broadcast
                if (!hasReceivedLocation) {
                    hasReceivedLocation = true;
                    updateStepper('DELIVERING');
                    showToast("Your package is out for delivery! 🏍️", 'success');
                    // Snap restaurant marker to driver's starting OSRM coordinate
                    if (restaurantMarker) {
                        restaurantMarker.setLatLng([cur.lat, cur.lng]);
                    }
                }

                // Animate driver marker
                if (!lastPos) {
                    driverMarker.setLatLng([cur.lat, cur.lng]);
                } else {
                    smoothMove(driverMarker, lastPos, cur);
                }

                routeLine.addLatLng([cur.lat, cur.lng]);

                // Calculate Distance
                const distKm = haversine(cur, customerLoc);
                document.getElementById("distance").innerText = `${distKm.toFixed(2)} km`;

                // Simulate realistic urban speed of 25-30 km/h
                let currentSpeedKmh = 25.0 + (Math.sin(now) * 2.5) + 2.5;
                if (currentSpeedKmh < 25.0) currentSpeedKmh = 25.0;
                if (currentSpeedKmh > 30.0) currentSpeedKmh = 30.0;
                document.getElementById("speed").innerText = `${currentSpeedKmh.toFixed(1)} km/h`;

                // Calculate ETA based on the realistic speed
                const etaMin = Math.ceil((distKm / currentSpeedKmh) * 60);
                document.getElementById("eta").innerText = distKm <= 0.02 ? "Arrived" : `${etaMin} min`;

                // Check for completion state
                if (d.driverState === 'DELIVERED' || distKm <= 0.02) {
                    updateStepper('DELIVERED');
                    triggerConfetti();
                    document.getElementById("success-overlay").classList.add("show");
                    socket.close();
                }

                lastPos = cur;
                lastTime = now;
            };

            socket.onclose = () => {
                console.log("WebSocket connection closed.");
            };

        } catch (error) {
            console.error(error);
            alert("Error initializing simulator order: " + error.message);
            resetTrackingButton();
        }
    }, (err) => {
        alert("Geolocation error: Please enable location permissions.");
        resetTrackingButton();
    });
}

function resetTrackingButton() {
    const btn = document.getElementById("track-btn");
    btn.disabled = false;
    btn.innerText = "⚡ Start Delivery Simulation";
}

function closeSuccessOverlay() {
    document.getElementById("success-overlay").classList.remove("show");
}