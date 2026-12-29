// Refresh only the readings; keyboard focus and unsaved forms stay in place.
async function updateReadings() {
    try {
        if (document.visibilityState === "visible") {
            const response = await fetch(location.href, {cache: "no-store"});
            if (response.ok) {
                const doc = new DOMParser().parseFromString(await response.text(), "text/html");
                const current = document.querySelector("[data-readings]");
                const next = doc.querySelector("[data-readings]");
                if (current && next && !current.contains(document.activeElement)) {
                    current.replaceWith(next);
                }
            }
        }
    } finally {
        window.setTimeout(() => updateReadings().catch(() => {}), 5000);
    }
}
window.setTimeout(() => updateReadings().catch(() => {}), 5000);
