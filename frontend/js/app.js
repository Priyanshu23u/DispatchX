let map;
let marker;
let polyline = null;

const destination = [12.9716, 77.5946];

// 🚗 Custom Icon
const carIcon = L.icon({
    iconUrl: "https://cdn-icons-png.flaticon.com/512/743/743922.png",
    iconSize: [40, 40]
});

function initMap() {
    const start = [12.9716, 77.5946];

    map = L.map('map').setView(start, 14);

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap contributors'
    }).addTo(map);

    marker = L.marker(start, { icon: carIcon }).addTo(map);
}

async function updateMarker(lat, lng) {
    const current = [lat, lng];

    marker.setLatLng(current);
    map.setView(current);

    await drawRoute(current, destination);
    await calculateETA(current, destination);
}

// 🔥 REAL ROUTE
async function drawRoute(current, destination) {

    const url = `https://router.project-osrm.org/route/v1/driving/${current[1]},${current[0]};${destination[1]},${destination[0]}?overview=full&geometries=geojson`;

    const res = await fetch(url);
    const data = await res.json();

    const coords = data.routes[0].geometry.coordinates;

    const route = coords.map(c => [c[1], c[0]]);

    if (polyline) map.removeLayer(polyline);

    polyline = L.polyline(route, { color: 'blue' }).addTo(map);
}

// 🔥 REAL ETA
async function calculateETA(current, destination) {

    const url = `https://router.project-osrm.org/route/v1/driving/${current[1]},${current[0]};${destination[1]},${destination[0]}?overview=false`;

    const res = await fetch(url);
    const data = await res.json();

    const duration = data.routes[0].duration;

    document.getElementById("eta").innerText =
        Math.round(duration / 60) + " mins";
}

window.onload = initMap;