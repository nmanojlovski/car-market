// Talking to the Spring Boot API. It uses HTTP Basic auth: every request carries the username and password.

export class ApiError extends Error {
    constructor(status, body) {
        super(body?.message || `HTTP ${status}`);
        this.status = status;
        this.body = body;
    }
}

// What the server answers a blocked account (SecurityConfig.BLOCKED_MESSAGE). It only says so when the
// password is right, so this is shown instead of the usual "wrong username or password".
const BLOCKED_MESSAGE = 'This account has been blocked';

export function isBlockedError(error) {
    return error instanceof ApiError && error.status === 401 && error.body?.message === BLOCKED_MESSAGE;
}

// The language chosen on the page ('en' or 'mk'), sent with every request, so that emails the server sends
// because of it (confirming the email, a new password) are in the same language. Set by LanguageProvider.
let requestLanguage = 'en';

export function setRequestLanguage(language) {
    requestLanguage = language;
}

function basicAuth({username, password}) {
    const bytes = new TextEncoder().encode(`${username}:${password}`);
    return 'Basic ' + btoa(String.fromCharCode(...bytes));
}

// One request to the backend. credentials is {username, password}, or null to send no login at all.
// body is sent as JSON, except FormData (file uploads), which the browser encodes itself. extraHeaders are
// added as they are (e.g. the "are you human" answer, see HumanCheck.jsx).
export async function request(method, path, body, credentials, extraHeaders = {}) {
    // X-Requested-With makes Spring Security answer a failed login with a plain 401
    // instead of a WWW-Authenticate challenge, which would pop up the browser's own login box
    const headers = {
        'Accept': 'application/json', 'Accept-Language': requestLanguage, 'X-Requested-With': 'XMLHttpRequest',
        ...extraHeaders,
    };
    if (credentials) {
        headers.Authorization = basicAuth(credentials);
    }
    const isUpload = body instanceof FormData;
    if (body !== undefined && !isUpload) {
        headers['Content-Type'] = 'application/json';
    }

    const response = await fetch(path, {
        method,
        headers,
        body: body === undefined || isUpload ? body : JSON.stringify(body),
    });
    const text = await response.text();
    let data = null;
    if (text) {
        try {
            data = JSON.parse(text);
        } catch {
            data = {message: text};
        }
    }
    if (!response.ok) {
        throw new ApiError(response.status, data);
    }
    return data;
}
