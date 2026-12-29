// Refresh only the readings; keyboard focus and unsaved forms stay in place.
async function updateReadings() {
    try {
        if (document.visibilityState === "visible") {
            const current = document.querySelector("[data-readings]");
            const response = await fetch(current.dataset.readings || location.href, {cache: "no-store"});
            if (response.ok) {
                const doc = new DOMParser().parseFromString(await response.text(), "text/html");
                const next = doc.querySelector("[data-readings]");
                if (next && !current.contains(document.activeElement)) {
                    current.replaceWith(next);
                    document.dispatchEvent(new Event("readingsupdated"));
                }
            }
        }
    } finally {
        window.setTimeout(() => updateReadings().catch(() => {}), 5000);
    }
}
window.setTimeout(() => updateReadings().catch(() => {}), 5000);
