import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import {useEffect, useRef} from 'react';
import {useLanguage} from '../i18n/LanguageContext.jsx';

// Macedonia, for a map with nothing on it yet
const START_VIEW = {center: [41.6, 21.75], zoom: 7};
const PIN_ZOOM = 15;

// The marker is drawn with CSS (.map-pin) instead of Leaflet's default picture, which Vite can't find
const pinIcon = L.divIcon({className: 'map-pin', iconSize: [28, 28], iconAnchor: [14, 28]});

// A map from OpenStreetMap, drawn with Leaflet. Without onChange it only shows the position (the seller's
// public page); with onChange the position can also be set by clicking the map or dragging the marker.
// position is {lat, lng} or null; a position with a zoom (from a search) also moves the map to it. Anyone can zoom and drag the map either way.
export default function LocationMap({position, onChange, label}) {
    const {t} = useLanguage();
    const container = useRef(null);
    const map = useRef(null);
    const marker = useRef(null);
    // Read by the map's handlers, which are made once: they must see the latest callback
    const change = useRef(onChange);
    change.current = onChange;
    const editable = Boolean(onChange);

    useEffect(() => {
        const created = L.map(container.current, {
            center: position ? [position.lat, position.lng] : START_VIEW.center,
            zoom: position ? PIN_ZOOM : START_VIEW.zoom,
            // The wheel zooms only after the map is clicked, so scrolling the page never gets stuck on it
            scrollWheelZoom: false,
        });
        L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
        }).addTo(created);
        created.on('focus click', () => created.scrollWheelZoom.enable());
        created.on('blur mouseout', () => created.scrollWheelZoom.disable());
        if (editable) {
            created.on('click', event => change.current?.({lat: event.latlng.lat, lng: event.latlng.lng}));
        }
        map.current = created;
        return () => {
            created.remove();
            map.current = null;
            marker.current = null;
        };
        // The map is made once; the effect below follows position
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [editable]);

    useEffect(() => {
        const current = map.current;
        if (!current) {
            return;
        }
        if (!position) {
            marker.current?.remove();
            marker.current = null;
            return;
        }
        const latLng = [position.lat, position.lng];
        if (marker.current) {
            marker.current.setLatLng(latLng);
        } else {
            marker.current = L.marker(latLng, {icon: pinIcon, draggable: editable, keyboard: false}).addTo(current);
            if (editable) {
                marker.current.on('dragend', () => {
                    const {lat, lng} = marker.current.getLatLng();
                    change.current?.({lat, lng});
                });
            }
        }
        if (position.zoom) {
            current.setView(latLng, position.zoom);
        } else if (!current.getBounds().contains(latLng)) {
            current.panTo(latLng);
        }
    }, [position?.lat, position?.lng, position?.zoom, editable]);

    return <div ref={container} className="location-map" role="region" aria-label={label ?? t('map.label')}/>;
}
