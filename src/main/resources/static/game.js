const mode = document.querySelector('#mode');
const start = document.querySelector('#start');
const login = document.querySelector('#login');
const message = document.querySelector('#message');
const timer = document.querySelector('#timer');

function post(url, body, headers) {
    if (location.protocol !== 'https:') throw new Error();
    return fetch(url, { method: 'POST', credentials: 'same-origin', redirect: 'error', body, headers });
}

async function begin(credentials) {
    start.disabled = mode.disabled = true;
    timer.textContent = "";
    login.hidden = true;
    message.textContent = '';
    try {
        if (credentials) {
            const response = await post('/login', credentials);
            if (response.status === 401) {
                login.hidden = false;
                message.textContent = 'Check your email and password and sign in again.';
                return;
            }
            if (!response.ok) throw new Error();
        }
        const response = await post('/api/anagram/attempts', JSON.stringify({mode: mode.value}),
            {'Content-Type': 'application/json'});
        if (response.status === 401) {
            message.textContent = 'Sign in to play a scored timed game.';
            login.hidden = false;
            return;
        }
        if (!response.ok) throw new Error();
        const attempt = await response.json();
        const now = Number(response.headers.get('X-Server-Time'));
        if (!now || !Number.isFinite(attempt.expiresAt) || attempt.mode !== mode.value) throw new Error();
        const deadline = performance.now() + attempt.expiresAt - now;
        const interval = setInterval(tick, 250);
        function tick() {
            const seconds = Math.ceil((deadline - performance.now()) / 1000);
            timer.textContent = Math.max(0, seconds) + ' seconds remaining';
            if (seconds <= 0) {
                clearInterval(interval);
                start.disabled = mode.disabled = false;
            }
        }
        start.textContent = 'Start game';
        tick();
        return;
    } catch {
        message.textContent = 'Unable to verify your account. Please try again.';
        start.textContent = 'Retry';
    } finally {
        if (!timer.textContent) start.disabled = mode.disabled = false;
    }
}

start.onclick = () => begin();
login.onsubmit = event => {
    event.preventDefault();
    const credentials = new URLSearchParams(new FormData(login));
    login.reset();
    return begin(credentials);
};
