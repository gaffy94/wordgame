const test = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const source = fs.readFileSync('src/main/resources/static/game.js', 'utf8');

function page(response, protocol = 'https:') {
    const elements = { '#mode': { value: 'HARD' } };
    const state = { requests: [], intervals: 0, elements, response };
    vm.runInNewContext(source, {
        document: { querySelector: id => elements[id] ||= {} },
        location: { protocol },
        performance: { now: () => 10 },
        setInterval: () => ++state.intervals,
        fetch: async (url, options) => {
            state.requests.push({ url, options });
            if (!state.response) throw new Error('private error');
            return state.response;
        }
    });
    return state;
}

test('guest sees a sign-in prompt without a countdown', async () => {
    const {elements, requests} = page({ status: 401 });
    await elements['#start'].onclick();
    assert.equal(elements['#login'].hidden, false);
    assert.equal(elements['#message'].textContent, 'Sign in to play a scored timed game.');
    assert.equal(elements['#timer'].textContent, '');
    assert.equal(requests[0].options.body, '{"mode":"HARD"}');
    assert.equal(requests[0].options.credentials, 'same-origin');
});

test('refuses insecure transport', async () => {
    const state = page({}, 'http:');
    await state.elements['#start'].onclick();
    assert.equal(state.requests.length, 0);
});

for (const status of [0, 500, 503]) {
    test('retains mode and retries after failure ' + status, async () => {
        const state = page(status && { status });
        const elements = state.elements;
        await elements['#start'].onclick();
        assert.equal(elements['#message'].textContent, 'Unable to verify your account. Please try again.');
        assert.equal(elements['#mode'].value, 'HARD');
        assert.equal(elements['#start'].textContent, 'Retry');
        assert.equal(elements['#start'].disabled, false);
        assert.equal(state.intervals, 0);
        state.response = { ok: true, headers: {get: () => '1000'},
            json: async () => ({mode: 'HARD', expiresAt: 31000}) };
        await elements['#start'].onclick();
        assert.equal(state.intervals, 1);
        assert.equal(elements['#timer'].textContent, '30 seconds remaining');
    });
}
