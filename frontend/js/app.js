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

let map, driverMarker, restaurantMarker, customerMarker, routeLine;
let lastPos = null;
let lastTime = null;
let hasReceivedLocation = false;
let isConfettiTriggered = false;

// 📏 Haversine Distance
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

// 🎬 Smooth marker transition animation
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
        setTimeout(() => toast.remove(), 4500);
    }, 4500);
}

// 📊 Stepper Updates
function updateStepper(state) {
    const steps = ['placed', 'preparing', 'delivering', 'delivered'];
    let activeIndex = 0;

    if (state === 'PLACED' || state === 'CREATED') {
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

// 🎉 Confetti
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

// 📍 Initialize Map and Place Markers
function initTrackingMap(pickup, delivery, driverId) {
    // Reset state
    lastPos = null;
    lastTime = null;
    hasReceivedLocation = false;
    isConfettiTriggered = false;

    // Remove map if exists
    if (map) {
        map.remove();
    }

    map = L.map("map").setView([pickup.lat, pickup.lng], 14);
    
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
        attribution: "© OpenStreetMap contributors"
    }).addTo(map);

    restaurantMarker = L.marker([pickup.lat, pickup.lng], { icon: shopIcon })
        .addTo(map)
        .bindPopup("<b>Restaurant</b><br>Pickup Point");
        
    customerMarker = L.marker([delivery.lat, delivery.lng], { icon: homeIcon })
        .addTo(map)
        .bindPopup("<b>You</b><br>Delivery Destination")
        .openPopup();

    driverMarker = L.marker([pickup.lat, pickup.lng], { icon: motorcycleIcon })
        .addTo(map)
        .bindPopup(`<b>Driver (${driverId})</b>`);

    routeLine = L.polyline([], { color: '#38bdf8', weight: 5, opacity: 0.8 }).addTo(map);

    const bounds = L.latLngBounds([pickup, delivery]);
    map.fitBounds(bounds, { padding: [50, 50] });
}

// 🚗 Live Update telemetry & marker
function updateTrackingUI(driverLat, driverLng, driverState, customerLat, customerLng) {
    const now = Date.now() / 1000;
    const cur = { lat: driverLat, lng: driverLng };
    const dest = { lat: customerLat, lng: customerLng };

    if (!hasReceivedLocation) {
        hasReceivedLocation = true;
        updateStepper('DELIVERING');
        showToast("Your package is out for delivery! 🏍️", 'success');
        // Snap restaurant marker to driver's starting OSRM coordinate
        if (restaurantMarker) {
            restaurantMarker.setLatLng([cur.lat, cur.lng]);
        }
    }

    if (!lastPos) {
        driverMarker.setLatLng([cur.lat, cur.lng]);
    } else {
        smoothMove(driverMarker, lastPos, cur);
    }

    routeLine.addLatLng([cur.lat, cur.lng]);

    // Distance
    const distKm = haversine(cur, dest);
    document.getElementById("distance").innerText = `${distKm.toFixed(2)} km`;

    // Simulate realistic urban speed of 25-30 km/h
    let currentSpeedKmh = 25.0 + (Math.sin(now) * 2.5) + 2.5;
    if (currentSpeedKmh < 25.0) currentSpeedKmh = 25.0;
    if (currentSpeedKmh > 30.0) currentSpeedKmh = 30.0;
    document.getElementById("speed").innerText = `${currentSpeedKmh.toFixed(1)} km/h`;

    // Calculate ETA based on the realistic speed
    const etaMin = Math.ceil((distKm / currentSpeedKmh) * 60);
    document.getElementById("eta").innerText = distKm <= 0.02 ? "Arrived" : `${etaMin} min`;

    // Status check
    if (driverState === 'DELIVERED' || distKm <= 0.02) {
        updateStepper('DELIVERED');
        triggerConfetti();
        document.getElementById("success-overlay").classList.add("show");
    }

    lastPos = cur;
    lastTime = now;
}

function closeSuccessOverlay() {
    document.getElementById("success-overlay").classList.remove("show");
}