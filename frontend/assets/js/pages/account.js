// "Account settings" page: profile and photo, email, password, delivery locations, preferences
// and two-step sign-in. Every change is saved straight away by its own form.
import { api } from '../core/api.js';
import { url } from '../core/config.js';
import { requireSignIn, setAuth, setTheme, isStaff } from '../core/auth.js';
import { $, esc, toast, roleLabel, avatarHtml, mountStoreChrome } from '../core/ui.js';

await mountStoreChrome();

let user = null;
let addresses = [];
let editingAddress = null;

// Fetches the account from the server, so the page always shows the current state, and draws it.
async function load() {
  user = await api('/auth/me');
  setAuth(user);
  render();
}

// Shows an error under a form.
const showError = (id, error) => { $(id).textContent = error.message; };
const clearError = id => { $(id).textContent = ''; };

// Draws every section from the account details.
function render() {
  $('#topAvatar').innerHTML = avatarHtml(user, 'lg');
  $('#topName').textContent = user.name;
  $('#topEmail').innerHTML = `${esc(user.email)} · <span class="badge">${roleLabel(user.role)}</span>`;
  $('#adminLink').hidden = !(isStaff(user) && !user.mfaSetupRequired);
  $('#adminLink').href = url('admin/index.html');
  // The picture in the page header too, so a new photo shows everywhere at once.
  const headerAvatar = document.querySelector('#siteHeader .avatar-link .avatar');
  if (headerAvatar) headerAvatar.outerHTML = avatarHtml(user);

  $('#photo').innerHTML = avatarHtml(user, 'xl');
  $('#removeAvatar').hidden = !user.avatar;
  $('#pfName').value = user.name;
  $('#pfPhone').value = user.phone || '';

  $('#emailStatus').innerHTML = `<p><b>${esc(user.email)}</b> ${user.emailVerified
    ? '<span class="status delivered">Confirmed</span>'
    : '<span class="status pending">Not confirmed</span> <button class="btn small ghost" id="resendVerify">Send the link again</button>'}</p>`;

  document.querySelector(`input[name="theme"][value="${user.theme || 'system'}"]`).checked = true;
  $('#nfEmail').checked = user.notifyEmail;
  $('#nfSms').checked = user.notifySms;
  $('#nfWhatsapp').checked = user.notifyWhatsapp;

  $('#mfaRequiredNote').hidden = !user.mfaSetupRequired;
  $('#mfaOff').hidden = user.mfaEnabled;
  $('#mfaOn').hidden = !user.mfaEnabled;
}

// ---------------- profile and photo ----------------

// Saves the name and contact phone.
$('#profileForm').addEventListener('submit', async e => {
  e.preventDefault();
  clearError('#profileError');
  try {
    user = await api('/account/profile', { method: 'PUT', body: { name: $('#pfName').value.trim(), phone: $('#pfPhone').value.trim() } });
    setAuth(user);
    render();
    toast('Profile saved');
  } catch (error) {
    showError('#profileError', error);
  }
});

// Uploads a new profile photo as soon as one is chosen. The server checks it and cuts it to a square.
$('#avatarFile').addEventListener('change', async e => {
  const file = e.target.files[0];
  if (!file) return;
  const form = new FormData();
  form.append('file', file);
  try {
    user = await api('/account/avatar', { method: 'POST', form });
    setAuth(user);
    render();
    toast('Photo updated');
  } catch (error) {
    toast(error.message);
  }
  e.target.value = '';
});

// Removes the photo, so the initials are shown again.
$('#removeAvatar').addEventListener('click', async () => {
  try {
    user = await api('/account/avatar', { method: 'DELETE' });
    setAuth(user);
    render();
    toast('Photo removed');
  } catch (error) {
    toast(error.message);
  }
});

// ---------------- email ----------------

// "Send the link again" for an unconfirmed email address.
document.addEventListener('click', async e => {
  if (!e.target.closest('#resendVerify')) return;
  try {
    toast((await api('/auth/resend-verification', { method: 'POST' })).message);
  } catch (error) {
    toast(error.message);
  }
});

// Changes the email address. The new one has to be confirmed with the link sent to it.
$('#emailForm').addEventListener('submit', async e => {
  e.preventDefault();
  clearError('#emailError');
  try {
    user = await api('/account/email', { method: 'POST', body: { email: $('#newEmail').value.trim(), password: $('#emailPassword').value } });
    setAuth(user);
    render();
    e.target.reset();
    e.target.closest('details').open = false;
    toast('Email changed. Open the link we sent to confirm it.');
  } catch (error) {
    showError('#emailError', error);
  }
});

// ---------------- password ----------------

// Changes the password after checking the two new ones match.
$('#passwordForm').addEventListener('submit', async e => {
  e.preventDefault();
  clearError('#passwordError');
  if ($('#newPassword').value !== $('#newPassword2').value) {
    $('#passwordError').textContent = 'The two new passwords do not match.';
    return;
  }
  try {
    await api('/account/password', { method: 'POST', body: { currentPassword: $('#curPassword').value, newPassword: $('#newPassword').value } });
    e.target.reset();
    toast('Password changed');
  } catch (error) {
    showError('#passwordError', error);
  }
});

// ---------------- delivery locations ----------------

// Fetches the saved locations and draws them.
async function loadAddresses() {
  addresses = await api('/account/addresses');
  $('#addressList').innerHTML = addresses.length ? addresses.map(a => `
    <div class="address">
      <div><b>${esc(a.label)}</b> ${a.isDefault ? '<span class="badge">Default</span>' : ''}<p>${esc(a.address)}</p></div>
      <div class="btn-row">
        <button class="btn small ghost" data-edit-address="${a.id}">Edit</button>
        ${a.isDefault ? '' : `<button class="btn small ghost" data-default-address="${a.id}">Make default</button>`}
        <button class="btn small danger" data-delete-address="${a.id}">Delete</button>
      </div>
    </div>`).join('') : '<p class="empty">No saved locations yet.</p>';
}

// Empties the location form and sets it back to "add".
function resetAddressForm() {
  editingAddress = null;
  $('#addressForm').reset();
  $('#addressFormTitle').textContent = 'Add a location';
  $('#addressCancel').hidden = true;
  clearError('#addressError');
}

// Saves the form: adds a new location or updates the one being edited.
$('#addressForm').addEventListener('submit', async e => {
  e.preventDefault();
  clearError('#addressError');
  const body = { label: $('#adLabel').value.trim(), address: $('#adAddress').value.trim(), makeDefault: $('#adDefault').checked };
  try {
    await api(editingAddress ? `/account/addresses/${editingAddress}` : '/account/addresses', { method: editingAddress ? 'PUT' : 'POST', body });
    toast('Location saved');
    resetAddressForm();
    loadAddresses();
  } catch (error) {
    showError('#addressError', error);
  }
});
$('#addressCancel').addEventListener('click', resetAddressForm);

// Edit, make default and delete buttons on each saved location.
$('#addressList').addEventListener('click', async e => {
  const edit = e.target.closest('[data-edit-address]');
  const makeDefault = e.target.closest('[data-default-address]');
  const del = e.target.closest('[data-delete-address]');
  if (edit) {
    const a = addresses.find(x => x.id === +edit.dataset.editAddress);
    editingAddress = a.id;
    $('#adLabel').value = a.label;
    $('#adAddress').value = a.address;
    $('#adDefault').checked = a.isDefault;
    $('#addressFormTitle').textContent = 'Edit location';
    $('#addressCancel').hidden = false;
    $('#adLabel').focus();
    return;
  }
  try {
    if (makeDefault) {
      const a = addresses.find(x => x.id === +makeDefault.dataset.defaultAddress);
      await api(`/account/addresses/${a.id}`, { method: 'PUT', body: { label: a.label, address: a.address, makeDefault: true } });
      toast(`${a.label} is now the default`);
    } else if (del) {
      const a = addresses.find(x => x.id === +del.dataset.deleteAddress);
      if (!confirm(`Delete "${a.label}"?`)) return;
      await api(`/account/addresses/${a.id}`, { method: 'DELETE' });
      if (editingAddress === a.id) resetAddressForm();
      toast('Location deleted');
    } else {
      return;
    }
    loadAddresses();
  } catch (error) {
    toast(error.message);
  }
});

// ---------------- preferences ----------------

// Shows the chosen theme straight away, before it is saved.
document.querySelectorAll('input[name="theme"]').forEach(radio =>
  radio.addEventListener('change', () => setTheme(radio.value)));

// Saves the theme and message choices.
$('#prefsForm').addEventListener('submit', async e => {
  e.preventDefault();
  clearError('#prefsError');
  const theme = document.querySelector('input[name="theme"]:checked').value;
  try {
    user = await api('/account/preferences', { method: 'PUT', body: {
      theme, notifyEmail: $('#nfEmail').checked, notifySms: $('#nfSms').checked, notifyWhatsapp: $('#nfWhatsapp').checked,
    } });
    setAuth(user);
    toast('Preferences saved');
  } catch (error) {
    showError('#prefsError', error);
  }
});

// ---------------- two-step sign-in ----------------

// Step 1 of switching on: confirm the password, then show the QR code and the secret to type by hand.
$('#mfaStart').addEventListener('submit', async e => {
  e.preventDefault();
  clearError('#mfaStartError');
  try {
    const setup = await api('/auth/mfa/setup', { method: 'POST', body: { password: $('#mfaPassword').value } });
    $('#mfaQr').src = setup.qrImage;
    $('#mfaSecret').textContent = setup.secret.replace(/(.{4})/g, '$1 ').trim();
    $('#mfaOff').hidden = true;
    $('#mfaScan').hidden = false;
    $('#mfaCode').focus();
    e.target.reset();
  } catch (error) {
    showError('#mfaStartError', error);
  }
});

// Step 2 of switching on: a code from the app proves it is set up. The recovery codes are then shown once.
$('#mfaConfirm').addEventListener('submit', async e => {
  e.preventDefault();
  clearError('#mfaConfirmError');
  try {
    const { recoveryCodes } = await api('/auth/mfa/enable', { method: 'POST', body: { code: $('#mfaCode').value.trim() } });
    await load();
    $('#mfaScan').hidden = true;
    $('#recoveryList').innerHTML = recoveryCodes.map(code => `<li>${esc(code)}</li>`).join('');
    $('#mfaCodes').hidden = false;
    e.target.reset();
    toast('Two-step sign-in is on');
  } catch (error) {
    showError('#mfaConfirmError', error);
  }
});

// Switching off needs the password and a current code.
$('#mfaDisable').addEventListener('submit', async e => {
  e.preventDefault();
  clearError('#mfaDisableError');
  try {
    await api('/auth/mfa/disable', { method: 'POST', body: { password: $('#offPassword').value, code: $('#offCode').value.trim() } });
    e.target.reset();
    await load();
    toast('Two-step sign-in is off');
  } catch (error) {
    showError('#mfaDisableError', error);
  }
});

if (requireSignIn()) {
  try {
    await load();
    await loadAddresses();
    if (location.hash) document.querySelector(location.hash)?.scrollIntoView();
  } catch (error) {
    $('#profile').innerHTML = `<p class="empty">${esc(error.message)}</p>`;
  }
}
