import { initializeApp } from "firebase/app";
import { getFirestore, doc, onSnapshot } from "firebase/firestore";
import { firebaseConfig } from "./firebase-config.js";

// Initialize Firebase
const app = initializeApp(firebaseConfig);
const db = getFirestore(app);

let map;
let marker;
let userPath;

// Get userId from URL
const urlParams = new URLSearchParams(window.location.search);
const userId = urlParams.get('id');

window.initMap = function () {
    // Default center (World view)
    map = new google.maps.Map(document.getElementById("map"), {
        center: { lat: 0, lng: 0 },
        zoom: 2,
        styles: [
            { elementType: "geometry", stylers: [{ color: "#242f3e" }] },
            { elementType: "labels.text.stroke", stylers: [{ color: "#242f3e" }] },
            { elementType: "labels.text.fill", stylers: [{ color: "#746855" }] },
            // ... (Dark mode styles)
        ],
        disableDefaultUI: true,
        zoomControl: true
    });

    if (userId) {
        startTracking();
    } else {
        document.getElementById('status').innerText = "Error: No user ID provided in URL";
    }
};

function startTracking() {
    // Reference the liveLocations collection (matching Android refinement)
    const docRef = doc(db, "liveLocations", userId);

    onSnapshot(docRef, (docSnap) => {
        if (docSnap.exists()) {
            const data = docSnap.data();
            const { latitude, longitude, updatedAt, isActive, name } = data;

            if (latitude && longitude) {
                const pos = { lat: latitude, lng: longitude };

                updateMarker(pos, name || "User");
                updateStatus(updatedAt, isActive);

                // Keep marker in center
                map.panTo(pos);
                if (map.getZoom() < 15) map.setZoom(17);
            }
        } else {
            document.getElementById('status').innerText = "Waiting for user location...";
        }
    }, (error) => {
        console.error("Firestore Listen Error:", error);
        document.getElementById('status').innerText = "Error connecting to tracking service.";
    });
}

function updateMarker(pos, name) {
    if (!marker) {
        marker = new google.maps.Marker({
            position: pos,
            map: map,
            title: name,
            icon: {
                path: google.maps.SymbolPath.CIRCLE,
                scale: 10,
                fillColor: "#FF5252",
                fillOpacity: 1,
                strokeWeight: 2,
                strokeColor: "#FFFFFF"
            }
        });
    } else {
        marker.setPosition(pos);
    }
}

function updateStatus(timestamp, isActive) {
    const statusEl = document.getElementById('status');
    const timeStr = timestamp ? new Date(timestamp.seconds * 1000).toLocaleTimeString() : "N/A";

    if (isActive === false) {
        statusEl.innerHTML = "🔴 SOS SESSION ENDED (Last update: " + timeStr + ")";
        statusEl.classList.remove('loading-pulse');
    } else {
        statusEl.innerHTML = "🟢 TRACKING LIVE • Last seen: " + timeStr;
        statusEl.classList.add('loading-pulse');
    }
}
