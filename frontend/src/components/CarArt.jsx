import {paintFor} from '../constants.js';

// Side view of a generic sports car. The body is painted in the car's color, or in the landing page's
// orange-to-red gradient when heroGradient is set.
export default function CarArt({color, heroGradient = false}) {
    const fill = heroGradient ? 'url(#hero-paint)' : (paintFor(color) || 'var(--orange)');
    return (
        <svg viewBox="0 0 240 104" className="car-art" aria-hidden="true">
            {heroGradient && (
                <defs>
                    <linearGradient id="hero-paint" x1="0" y1="0" x2="1" y2="0">
                        <stop offset="0" stopColor="#ff9500"/>
                        <stop offset=".55" stopColor="#ff4d00"/>
                        <stop offset="1" stopColor="#c8120a"/>
                    </linearGradient>
                </defs>
            )}
            <ellipse className="car-shadow" cx="121" cy="95" rx="106" ry="5"/>
            <path className="car-body" style={{fill}}
                  d="M14 78C13 68 20 61 34 59L72 53C86 41 102 31 126 29L150 29C170 30 184 39 197 49L219 54C228 56 231 65 229 78L199 78A19 19 0 0 0 161 78L81 78A19 19 0 0 0 43 78Z"/>
            <path className="car-glass" d="M82 53C94 43 106 36 126 35L137 35L137 53Z"/>
            <path className="car-glass" d="M143 35L150 35C165 36 176 42 187 50L143 53Z"/>
            <path className="car-line" d="M38 66C100 63 160 62 224 64"/>
            <rect className="headlight" x="16" y="63" width="12" height="4" rx="2"/>
            <rect className="taillight" x="220" y="59" width="9" height="4" rx="2"/>
            <circle className="tyre" cx="62" cy="80" r="15"/>
            <circle className="rim" cx="62" cy="80" r="6.5"/>
            <circle className="tyre" cx="180" cy="80" r="15"/>
            <circle className="rim" cx="180" cy="80" r="6.5"/>
        </svg>
    );
}
