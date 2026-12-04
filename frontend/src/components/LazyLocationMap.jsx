import {lazy, Suspense} from 'react';

// Leaflet is big and only some pages have a map, so it is downloaded only when one is about to be shown
const LocationMap = lazy(() => import('./LocationMap.jsx'));

export default function LazyLocationMap(props) {
    return (
        <Suspense fallback={<div className="location-map" aria-hidden="true"/>}>
            <LocationMap {...props}/>
        </Suspense>
    );
}
