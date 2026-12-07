// A random number for this browser tab, sent with searches: priority listings come in a random order of their own
// for each visitor, which stays the same while they page through (see the README's "Promoting a listing")
const SEED_KEY = 'car-market-priority-seed';

function loadSeed() {
    const fresh = String(Math.floor(Math.random() * 2 ** 31));
    try {
        const saved = sessionStorage.getItem(SEED_KEY);
        if (saved) {
            return saved;
        }
        sessionStorage.setItem(SEED_KEY, fresh);
    } catch {
        // Storage can be unavailable; the order then changes with each page load
    }
    return fresh;
}

export const PRIORITY_SEED = loadSeed();
