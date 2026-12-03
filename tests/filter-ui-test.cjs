// Run from the project root: node tests/filter-ui-test.cjs
const fs = require('node:fs');
const vm = require('node:vm');
const assert = require('node:assert/strict');

const html = fs.readFileSync('concerttracker.com/index.html', 'utf8');
const scripts = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(match => match[1]);
const source = scripts.find(script => script.includes('async function onSearch'));
const elements = {};
function element(id) {
  if (!elements[id]) elements[id] = {
    value: '', innerHTML: '', textContent: '', hidden: true,
    listeners: {}, style: {},
    addEventListener(type, listener) { this.listeners[type] = listener; }
  };
  return elements[id];
}
element('priceSort').value = 'date';
const requests = [];
const context = vm.createContext({
  document: {
    getElementById: element,
    querySelector: element,
    querySelectorAll: () => []
  },
  setTimeout, clearTimeout,
  fetch(url) {
    return new Promise(resolve => requests.push({url, resolve}));
  }
});
vm.runInContext(source, context);
function answer(request, data, ok = true) {
  request.resolve({ok, json: async () => data});
}
const pause = () => new Promise(resolve => setImmediate(resolve));
const event = {preventDefault() {}};

(async function () {
  answer(requests[0], []);
  await pause();
  element('searchInput').value = 'Pop & Jazz';
  element('zipInput').value = '22030';
  element('zipForm').listeners.submit(event);
  let params = new URL(requests.at(-1).url, 'http://localhost').searchParams;
  assert.equal(params.get('q'), 'Pop & Jazz');
  assert.equal(params.get('zip'), '22030');
  assert.equal(params.get('order'), 'date');
  const oldRequest = requests.at(-1);

  element('priceSort').value = 'desc';
  element('priceSort').listeners.change();
  params = new URL(requests.at(-1).url, 'http://localhost').searchParams;
  assert.equal(params.get('q'), 'Pop & Jazz');
  assert.equal(params.get('zip'), '22030');
  assert.equal(params.get('order'), 'desc');
  answer(requests.at(-1), [{id: 1, name: 'Current Show', venue: 'Hall', city: 'Test', zipCode: '22030', genre: 'Pop', date: '2027-01-01', priceRange: '$20', seatRating: 'Good', ticketUrl: 'https://example.com'}]);
  await pause();
  answer(oldRequest, []);
  await pause();
  assert.ok(element('#cardView .boxlist').innerHTML.includes('Current Show'));
  assert.ok(element('#quickView table').innerHTML.includes('Current Show'));
  assert.equal(element('resultsMessage').hidden, true);

  element('zipInput').value = '';
  element('zipForm').listeners.submit(event);
  params = new URL(requests.at(-1).url, 'http://localhost').searchParams;
  assert.equal(params.get('zip'), '');
  assert.equal(params.get('q'), 'Pop & Jazz');
  assert.equal(params.get('order'), 'desc');
  answer(requests.at(-1), []);
  await pause();
  assert.equal(element('resultsMessage').textContent, 'No concerts found');

  element('zipInput').value = 'bad';
  element('searchForm').listeners.submit(event);
  answer(requests.at(-1), {error: 'ZIP code must be 5 digits'}, false);
  await pause();
  assert.equal(element('resultsMessage').textContent, 'ZIP code must be 5 digits');
  assert.equal(element('resultsMessage').hidden, false);
  console.log('UI checks passed: combined filters, ZIP reset, both views, old response ignored, empty result and ZIP error.');
})().catch(error => { console.error(error); process.exitCode = 1; });
