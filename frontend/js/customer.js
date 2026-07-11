// 🔧 Change this to your Render backend URL when deploying
const BACKEND_URL = "http://localhost:8080";
const WS_URL = BACKEND_URL.replace(/^http/, "ws");

let map, driverMarker, routeLine;
let lastPos = null;

function haversine(a, b) {
  const R = 6371;
  const dLat = (b.lat - a.lat) * Math.PI/180;
  const dLng = (b.lng - a.lng) * Math.PI/180;
  const s =
    Math.sin(dLat/2)**2 +
    Math.cos(a.lat*Math.PI/180) *
    Math.cos(b.lat*Math.PI/180) *
    Math.sin(dLng/2)**2;
  return 2 * R * Math.atan2(Math.sqrt(s), Math.sqrt(1-s));
}

function smoothMove(marker, from, to, ms=800) {
  const steps = 20;
  let i = 0;
  const dLat = (to.lat - from.lat)/steps;
  const dLng = (to.lng - from.lng)/steps;

  const timer = setInterval(() => {
    i++;
    const lat = from.lat + dLat*i;
    const lng = from.lng + dLng*i;
    marker.setLatLng([lat, lng]);
    if (i >= steps) clearInterval(timer);
  }, ms/steps);
}

async function trackOrder() {

  navigator.geolocation.getCurrentPosition(async (pos) => {
    const c = { lat: pos.coords.latitude, lng: pos.coords.longitude };

    // create + assign
    const orderId = "ORD" + Date.now();
    const res = await fetch(
      `${BACKEND_URL}/order/create?orderId=${orderId}&pickupLat=${c.lat + 0.01}&pickupLng=${c.lng + 0.01}&deliveryLat=${c.lat}&deliveryLng=${c.lng}`,
      { method: "POST" }
    );
    const order = await res.json();
    if (!order || !order.driverId) {
      alert("No driver available"); return;
    }

    map = L.map("map").setView([c.lat, c.lng], 13);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png").addTo(map);

    L.marker([c.lat, c.lng]).addTo(map).bindPopup("You").openPopup();
    driverMarker = L.marker([c.lat, c.lng]).addTo(map).bindPopup("Driver");

    routeLine = L.polyline([], { weight: 4 }).addTo(map);

    const socket = new WebSocket(`${WS_URL}/ws/location/${orderId}`);

    socket.onmessage = (e) => {
      const d = JSON.parse(e.data);
      if (d.driverId !== order.driverId) return;

      const cur = { lat: d.lat, lng: d.lng };

      if (!lastPos) {
        driverMarker.setLatLng([cur.lat, cur.lng]);
      } else {
        smoothMove(driverMarker, lastPos, cur);
      }

      routeLine.addLatLng([cur.lat, cur.lng]);

      const distKm = haversine(cur, c);
      const speedKmh = 30; // assume
      const etaMin = Math.round((distKm / speedKmh) * 60);

      document.getElementById("info").innerText =
        `Driver: ${d.driverId} | Distance: ${distKm.toFixed(2)} km | ETA: ${etaMin} min`;

      lastPos = cur;
    };
  });
}