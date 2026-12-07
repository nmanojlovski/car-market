export const SELLER_TYPES = ['INDIVIDUAL', 'COMPANY'];

export const FUEL_TYPES = ['PETROL', 'DIESEL', 'HYBRID', 'ELECTRIC', 'LPG'];

export const TRANSMISSIONS = ['MANUAL', 'AUTOMATIC'];

// How the car list can be sorted; the first is the default
export const SORT_ORDERS = ['newest', 'price-asc', 'price-desc', 'year-desc', 'mileage-asc'];

export const BRANDS = [
    'Alfa Romeo', 'Aston Martin', 'Audi', 'Bentley', 'BMW', 'Chevrolet', 'Citroën', 'Cupra', 'Dacia', 'Ferrari',
    'Fiat', 'Ford', 'Honda', 'Hyundai', 'Jaguar', 'Jeep', 'Kia', 'Lamborghini', 'Land Rover', 'Lexus', 'Maserati',
    'Mazda', 'Mercedes-Benz', 'Mini', 'Mitsubishi', 'Nissan', 'Opel', 'Peugeot', 'Porsche', 'Renault', 'Seat',
    'Škoda', 'Subaru', 'Suzuki', 'Tesla', 'Toyota', 'Volkswagen', 'Volvo',
];

// Color names offered when listing a car (stored in English), and the paint used to draw each one
export const COLORS = {
    Black: '#141416', White: '#f1f1f1', Silver: '#c3c7cc', Grey: '#7c8087', Blue: '#1f5fd1', 'Dark blue': '#1d2b5c',
    Red: '#d4161a', Burgundy: '#7a1426', Green: '#2e7d36', Yellow: '#f5c400', Orange: '#ff7a00', Brown: '#6b4428',
    Beige: '#d9c9a6', Gold: '#c9a227', Purple: '#6b2fa3',
};

export const CURRENCIES = [['EUR', 'EUR (€)'], ['MKD', 'MKD (ден.)']];

// Denars for one euro: the same fixed rate the backend uses to compare prices (Currency.java)
export const MKD_PER_EUR = 61.5;

// How long the orange card and the priority listing last once a seller turns them on (PromotionServiceImpl)
export const PROMOTION_DAYS = 30;

const NEWEST_YEAR = new Date().getFullYear() + 1;
export const YEARS = Array.from({length: NEWEST_YEAR - 1950 + 1}, (_, index) => NEWEST_YEAR - index);

// The paint for a color name: our own shade for the listed colors, the CSS color for anything else
export function paintFor(color) {
    if (COLORS[color]) {
        return COLORS[color];
    }
    return color && CSS.supports('color', color) ? color : null;
}

export function emptyToNull(value) {
    const trimmed = (value || '').trim();
    return trimmed === '' ? null : trimmed;
}

// Why a listing or seller can be reported, in the order the report window offers them (the server takes the same)
export const REPORT_REASONS = ['ABUSE', 'WRONG_INFO', 'WRONG_PHOTOS', 'FRAUD', 'SPAM', 'SOLD', 'OTHER'];

// Sent on window when an admin changes something the open-reports count in the top bar depends on
export const ADMIN_CHANGED = 'car-market:admin-changed';
