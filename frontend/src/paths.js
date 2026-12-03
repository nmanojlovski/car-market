import {useEffect} from 'react';
import {useLocation, useNavigate} from 'react-router-dom';

// Car and seller pages have readable addresses: /cars/volkswagen-golf-7-2018-<id>, /sellers/auto-plus-<id>.
// The words (the "slug") come from the API with each car and seller; the id at the end is what finds them,
// so an address with old words, or none, still works and is then swapped for the current one.

const TRAILING_ID = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

function withSlug(slug, id) {
    return slug ? `${slug}-${id}` : id;
}

export function carPath(car) {
    return `/cars/${withSlug(car.slug, car.id)}`;
}

// The slug is left out where it isn't known (e.g. in the admin lists): the seller's page then puts it in
export function sellerPath(id, slug) {
    return `/sellers/${withSlug(slug, id)}`;
}

// The id at the end of the address's last part, which is the id itself when the address has no words
export function idFromKey(key) {
    const match = key.match(TRAILING_ID);
    return match ? match[0].toLowerCase() : key;
}

// Once the page knows its car or seller, it shows their current address, keeping ?page= and the like.
// The browser's history keeps one entry, as if the link had pointed there all along.
export function useCanonicalPath(path) {
    const location = useLocation();
    const navigate = useNavigate();
    useEffect(() => {
        if (path && location.pathname !== path) {
            navigate({pathname: path, search: location.search}, {replace: true});
        }
    }, [path, location.pathname, location.search, navigate]);
}
