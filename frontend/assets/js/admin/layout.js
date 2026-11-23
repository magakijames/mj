// Shared by every admin page: checks who is signed in and draws the admin header and menu.
import { api } from '../core/api.js';
import { url, ADMIN_PAGES } from '../core/config.js';
import { setAuth, isStaff, requireSignIn, signOut } from '../core/auth.js';
import { notificationLink, watchNotifications } from '../core/notifications.js';
import { loadSettings } from '../core/settings.js';
import { $, esc, roleLabel, applyShopName, toast, avatarHtml, enablePasswordToggles, wireMenuToggle } from '../core/ui.js';

// The menu label for an admin page. Support staff see "Customers" where the super admin sees "Users".
export const pageLabel = (page, user) => (page.key === 'users' && user.role !== 'SUPER_ADMIN' ? 'Customers' : page.label);

// Opens an admin page. Returns the signed-in staff member, or null after sending the visitor elsewhere.
// The role is re-read from the server, so a change made by the admin shows up straight away.
// Visitors who are not signed in go to the sign-in page; customers go to the store; administrators
// who have not set up two-step sign-in go to their Account page; staff without access to this page
// go to the dashboard.
export async function openAdminPage(pageKey) {
  if (!requireSignIn()) return null;
  let user;
  try {
    user = await api('/auth/me');
  } catch (error) {
    document.body.innerHTML = `<p class="empty">${esc(error.message)}</p>`;
    return null;
  }
  setAuth(user);

  const page = ADMIN_PAGES.find(p => p.key === pageKey);
  if (!isStaff(user)) { location.href = url('index.html'); return null; }
  // Administrators must switch on two-step sign-in first; until then the server refuses their requests.
  if (user.mfaSetupRequired) { location.href = url('pages/account.html'); return null; }
  if (!page.roles.includes(user.role)) { location.href = url('admin/index.html'); return null; }

  const settings = await loadSettings();
  applyShopName(settings);
  const menu = ADMIN_PAGES.filter(p => p.roles.includes(user.role));
  $('#adminHeader').innerHTML = `
    <header class="header admin-header">
      <a class="logo" href="${url('admin/index.html')}">${esc(settings.shop_name)}<small>Admin area</small></a>
      <div class="quick">
        <a class="avatar-link" href="${url('pages/account.html')}" title="Account settings" aria-label="Account settings">${avatarHtml(user)}</a>
        <button class="menu-toggle" aria-controls="adminMenu" aria-expanded="false">Menu</button>
      </div>
      <nav class="admin-nav" id="adminMenu" aria-label="Admin">
        ${menu.map(p => `<a href="${url(p.path)}" ${p.key === pageKey ? 'class="on" aria-current="page"' : ''}>${pageLabel(p, user)}</a>`).join('')}
      </nav>
      <div class="actions">
        <span class="who">${esc(user.name)} <span class="badge">${roleLabel(user.role)}</span></span>
        ${notificationLink()}
        <a class="link" href="${url('index.html')}">View store</a>
        <button class="link" id="signOutBtn">Sign out</button>
      </div>
    </header>`;
  $('#signOutBtn').addEventListener('click', signOut);
  wireMenuToggle($('#adminHeader .header'));
  enablePasswordToggles();
  watchNotifications(count => toast(count === 1 ? 'You have a new notification' : `You have ${count} new notifications`));
  return user;
}

// Shows an error message in place of a page section.
export function showError(target, error) {
  $(target).innerHTML = `<p class="empty">${esc(error.message)}</p>`;
}
