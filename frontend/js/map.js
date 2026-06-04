let map;
let marker;
let polyline;
let destination = null;

let lastPosition = null;
let lastTime = null;

// 🚗 Car icon
const carIcon = L.icon({
    iconUrl: "https://cdn-icons-png.flaticon.com/512/743/743922.png",
    iconSize: [40, 40],
    iconAnchor: [20, 20]
});

// 📍 Initialize
function initMap() {

    map = L.map('map').setView([12.9716, 77.5946], 13);

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap'
    }).addTo(map);

    navigator.geolocation.getCurrentPosition(position => {

        const lat = position.coords.latitude;
        const lng = position.coords.longitude;

        marker = L.marker([lat, lng], { icon: carIcon }).addTo(map);

        map.setView([lat, lng], 14);

        // 📦 Customer ~3 km away
        destination = [lat + 0.027, lng + 0.01];

        L.marker(destination).addTo(map)
            .bindPopup("Customer");

    });
}

// 🎬 Smooth animation
function animateMarker(from, to, duration = 1000) {

    const frames = 30;
    const interval = duration / frames;

    let i = 0;

    const deltaLat = (to[0] - from[0]) / frames;
    const deltaLng = (to[1] - from[1]) / frames;

    const animation = setInterval(() => {

        if (i >= frames) {
            clearInterval(animation);
            return;
        }

        const lat = from[0] + deltaLat * i;
        const lng = from[1] + deltaLng * i;

        marker.setLatLng([lat, lng]);

        i++;

    }, interval);
}

// 🚗 Update location
async function updateMap(lat, lng) {

    if (!destination || !marker) return;

    const current = [lat, lng];

    if (lastPosition) {
        animateMarker(lastPosition, current);
    } else {
        marker.setLatLng(current);
    }

    map.setView(current);

    calculateSpeed(current);
    await drawRoute(current);
    await calculateETA(current);

    lastPosition = current;
}

// 🛣️ Route
async function drawRoute(current) {

    const url = `https://router.project-osrm.org/route/v1/driving/${current[1]},${current[0]};${destination[1]},${destination[0]}?overview=full&geometries=geojson`;

    const res = await fetch(url);
    const data = await res.json();

    const routeData = data.routes[0];

    const coords = routeData.geometry.coordinates;
    const route = coords.map(c => [c[1], c[0]]);

    if (polyline) map.removeLayer(polyline);

    polyline = L.polyline(route, { color: 'blue' }).addTo(map);

    document.getElementById("distance").innerText =
        (routeData.distance / 1000).toFixed(2) + " km";
}

// ⏱️ ETA
async function calculateETA(current) {

    const url = `https://router.project-osrm.org/route/v1/driving/${current[1]},${current[0]};${destination[1]},${destination[0]}`;

    const res = await fetch(url);
    const data = await res.json();

    document.getElementById("eta").innerText =
        Math.round(data.routes[0].duration / 60) + " mins";
}

// ⚡ Speed
function calculateSpeed(current) {

    const now = Date.now();

    if (lastPosition && lastTime) {

        const dist = getDistance(lastPosition, current);
        const timeDiff = (now - lastTime) / 3600000;

        const speed = dist / timeDiff;

        document.getElementById("speed").innerText =
            speed.toFixed(2) + " km/h";
    }

    lastPosition = current;
    lastTime = now;
}

// 📏 Haversine
function getDistance([lat1, lon1], [lat2, lon2]) {

    const R = 6371;

    const dLat = (lat2 - lat1) * Math.PI / 180;
    const dLon = (lon2 - lon1) * Math.PI / 180;

    const a =
        Math.sin(dLat/2)**2 +
        Math.cos(lat1*Math.PI/180) *
        Math.cos(lat2*Math.PI/180) *
        Math.sin(dLon/2)**2;

    return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
}

window.onload = initMap;