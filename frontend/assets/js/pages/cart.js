// Cart and checkout page.
import { api } from '../core/api.js';
import { url } from '../core/config.js';
import { getUser } from '../core/auth.js';
import { getCart, setQuantity, clearCart } from '../core/cart-store.js';
import { $, esc, money, imageUrl, refreshCartCount, mountStoreChrome } from '../core/ui.js';

await mountStoreChrome();

let products = [];

// Draws the cart lines, the total and the checkout panel.
function render() {
  const cart = getCart();
  const lines = cart.map((line, index) => ({ line, index, product: products.find(p => p.id === line.productId) }));
  const total = lines.reduce((sum, { line, product }) => sum + (product ? product.price * line.quantity : 0), 0);

  $('#cartLines').innerHTML = lines.length ? lines.map(({ line, index, product }) => product ? `
    <div class="ci">
      <img src="${esc(imageUrl(product.image))}" alt="">
      <div class="ci-info"><b>${esc(product.name)}</b><span class="meta">${esc(line.color)} · ${esc(line.size)}</span><span class="meta">${money(product.price)} each</span></div>
      <div class="qty">
        <button data-step="-1" data-index="${index}" aria-label="One fewer ${esc(product.name)}">−</button>
        <span>${line.quantity}</span>
        <button data-step="1" data-index="${index}" aria-label="One more ${esc(product.name)}">+</button>
      </div>
      <b class="ci-total">${money(product.price * line.quantity)}</b>
    </div>` : `
    <div class="ci"><div class="ci-info"><b>This product is no longer sold</b></div>
      <button class="link" data-step="-999" data-index="${index}">Remove</button></div>`).join('')
    : `<p class="empty">Your cart is empty. <a href="${url('index.html')}">Browse caps</a>.</p>`;

  $('#cartTotal').textContent = money(total);
  $('#checkout').hidden = !lines.length;
  $('#signInNote').hidden = !!getUser();
  $('#checkoutForm').hidden = !getUser();
  refreshCartCount();
}

// The − and + buttons (and "Remove") change a line's quantity.
$('#cartLines').addEventListener('click', e => {
  const button = e.target.closest('[data-step]');
  if (!button) return;
  const index = +button.dataset.index;
  setQuantity(index, getCart()[index].quantity + +button.dataset.step);
  render();
});

$('#signInLink').href = url('pages/login.html') + '?next=' + encodeURIComponent(location.href);

let savedAddresses = [];
const NEW_ADDRESS = 'new';

// Fills in checkout from the account: the contact phone, and the saved delivery locations to choose
// from (the default one picked first). "Another address" shows the box for typing a new one.
async function prefillCheckout() {
  if (!getUser()) return;
  try {
    const [me, addresses] = await Promise.all([api('/auth/me'), api('/account/addresses')]);
    if (me.phone && !$('#phone').value) $('#phone').value = me.phone;
    savedAddresses = addresses;
  } catch { /* checkout still works by typing everything in */ }
  if (savedAddresses.length) {
    $('#savedAddress').innerHTML = savedAddresses.map(a =>
      `<option value="${a.id}">${esc(a.label)}: ${esc(a.address)}</option>`).join('')
      + `<option value="${NEW_ADDRESS}">Another address…</option>`;
    $('#savedField').hidden = false;
  }
  showAddressBox();
}

// Shows the typed-address box (and "save it") only when no saved location is chosen.
function showAddressBox() {
  const typing = !savedAddresses.length || $('#savedAddress').value === NEW_ADDRESS;
  $('#addressField').hidden = !typing;
  $('#address').required = typing;
  $('#saveField').hidden = !typing;
}
$('#savedAddress').addEventListener('change', showAddressBox);

// Places the order: sends the cart lines, phone and address; the backend works out the prices.
// Payment happens next, on the "My orders" page.
$('#checkoutForm').addEventListener('submit', async e => {
  e.preventDefault();
  const error = $('#formError');
  error.textContent = '';
  const items = getCart().filter(line => products.some(p => p.id === line.productId));
  const chosen = savedAddresses.find(a => String(a.id) === $('#savedAddress').value);
  const address = chosen && $('#addressField').hidden ? chosen.address : $('#address').value.trim();
  try {
    if (!chosen && $('#saveAddress').checked) {
      await api('/account/addresses', { method: 'POST', body: { label: 'Saved at checkout', address, makeDefault: false } });
    }
    const order = await api('/orders', { method: 'POST', body: { items, phone: $('#phone').value.trim(), address } });
    clearCart();
    location.href = url('pages/orders.html') + '?placed=' + order.id;
  } catch (err) {
    error.textContent = err.message;
  }
});

// Load the products (for names, photos and prices) and draw the page.
try {
  products = await api('/products');
  render();
  prefillCheckout();
} catch (error) {
  $('#cartLines').innerHTML = `<p class="empty">${esc(error.message)}</p>`;
}
