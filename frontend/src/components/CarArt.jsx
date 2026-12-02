import {paintFor} from '../constants.js';

// Side view of a generic sports car painted in the car's color, shown for cars without photos
export default function CarArt({color}) {
    const fill = paintFor(color) || 'var(--orange)';
    return (
        <svg viewBox="0 0 240 104" className="car-art" aria-hidden="true">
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
